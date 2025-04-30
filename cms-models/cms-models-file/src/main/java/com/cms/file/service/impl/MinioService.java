package com.cms.file.service.impl;

import cn.hutool.core.io.IoUtil;
import com.alibaba.nacos.common.utils.IoUtils;
import com.alibaba.nacos.common.utils.StringUtils;
import com.cms.common.core.exception.ServiceException;
import com.cms.file.config.MinioConfig;
import com.cms.file.domain.SysFile;
import com.cms.file.service.SysFileService;
import com.cms.file.utils.FileUploadUtils;
import io.minio.*;
import io.minio.errors.*;
import org.apache.commons.io.FilenameUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class MinioService implements SysFileService {

    @Resource
    private MinioConfig minioConfig;

    @Resource
    private MinioClient minioClient;

    /**
     * 文件上传接口
     *
     * @param file 上传的文件
     * @return 访问地址
     */
    @Override
    public String uploadFile(MultipartFile file) {
        try {
            // 1、更改文件名称
            String newFileName = FileUploadUtils.extractFileName(file);

            // 2、获取输入流
            InputStream inputStream = file.getInputStream();

            // 3、向 Minio 上传文件
            this.minioClient.putObject(PutObjectArgs
                    .builder()
                    .bucket(this.minioConfig.getFileBucketName())
                    .object(newFileName)
                    .stream(inputStream, file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build()
            );

            // 4、关闭网络流
            IoUtils.closeQuietly(inputStream);

            // 5、返回访问路径
            return "/" + this.minioConfig.getFileBucketName() + "/" + newFileName;
        } catch (Exception e) {
            e.printStackTrace();
            throw new ServiceException("上传文件失败!");
        }
    }

    @Override
    public boolean viewImage(HttpServletResponse response, SysFile file) {
        String fileName = file.getUrl();
        if (StringUtils.isEmpty(fileName)) {
            throw new ServiceException("文件名为空!");
        }

        try {
            String path;
            if (fileName.startsWith("http")) {
                URI uri = new URI(fileName);
                path = uri.getPath();
            } else {
                path = fileName;
            }

            List<String> pathSegments = Arrays.stream(path.split("/"))
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());

            if (pathSegments.size() < 1) {
                throw new ServiceException("文件路径格式错误");
            }
            String bucket = pathSegments.get(0);
            String filePath = pathSegments.size() > 1
                    ? String.join("/", pathSegments.subList(1, pathSegments.size()))
                    : "";

            StatObjectResponse stat = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(bucket)
                            .object(filePath)
                            .build()
            );

            String originalFileName = FilenameUtils.getName(filePath);
            String encodedFileName = URLEncoder.encode(originalFileName, StandardCharsets.UTF_8.name())
                    .replace("+", "%20")
                    .replaceAll("\\*", "%2A");

            // inline模式
            String contentDisposition = String.format(
                    "inline; filename=\"%s\"; filename*=UTF-8''%s",
                    originalFileName,
                    encodedFileName
            );

            response.setContentType(stat.contentType());
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION, contentDisposition);

            try (InputStream in = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucket)
                            .object(filePath)
                            .build());
                 ServletOutputStream os = response.getOutputStream()) {
                IoUtil.copy(in, os);
                return true;
            }
        } catch (Exception e) {
            try {
                System.out.println("文件下载失败: " + e.getMessage());
                if (!response.isCommitted()) {
                    response.reset(); // 重置响应
                    response.setContentType("application/json");
                    response.getWriter().write("{\"code\":500,\"msg\":\"文件下载失败\"}");
                }
            } catch (IOException ex) {
                ex.printStackTrace();
            }
            return false;
        }
    }

    @Override
    public boolean download(HttpServletResponse response, SysFile file) {
        String fileName = file.getUrl();
        if (StringUtils.isEmpty(fileName)) {
            throw new ServiceException("文件名为空!");
        }

        try {
            // 1. 解析存储桶和文件路径
            String path;
            if (fileName.startsWith("http")) {
                URI uri = new URI(fileName);
                path = uri.getPath(); // 获取路径部分
            } else {
                path = fileName;
            }

            // 2. 分割路径段，提取存储桶和文件路径
            List<String> pathSegments = Arrays.stream(path.split("/"))
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());

            if (pathSegments.size() < 1) {
                throw new ServiceException("文件路径格式错误，无法解析存储桶");
            }
            String bucket = pathSegments.get(0); // 存储桶名称
            String filePath = pathSegments.size() > 1
                    ? String.join("/", pathSegments.subList(1, pathSegments.size()))
                    : "";

            if (StringUtils.isEmpty(bucket) || StringUtils.isEmpty(filePath)) {
                throw new ServiceException("文件路径格式错误，存储桶或文件路径为空");
            }

            // 3. 从 Minio 下载文件流
            try (InputStream in = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucket)
                            .object(filePath)
                            .build());
                 ServletOutputStream os = response.getOutputStream()) {

                // 4. 设置响应头
                String originalFileName = FilenameUtils.getName(filePath);
                System.out.println(originalFileName);

                String encodedFileName = URLEncoder.encode(originalFileName, StandardCharsets.UTF_8.name())
                        .replace("+", "%20")
                        .replaceAll("\\*", "%2A");

                String extension = FilenameUtils.getExtension(originalFileName).toLowerCase();
                String contentType = getContentTypeByExtension(extension);

                response.setContentType(contentType);

                // 2. 兼容浏览器
                String contentDisposition = String.format(
                        "attachment; filename=\"%s\"; filename*=UTF-8''%s",
                        originalFileName,
                        encodedFileName
                );
                response.setHeader(HttpHeaders.CONTENT_DISPOSITION, contentDisposition);


                // 5. 将文件流写入响应
                IoUtil.copy(in, os);
                os.flush();
                response.flushBuffer();
                return true;
            }
        } catch (Exception e) {
            try {
                System.out.println("文件下载失败: " + e.getMessage());
                if (!response.isCommitted()) {
                    response.reset(); // 重置响应
                    response.setContentType("application/json");
                    response.getWriter().write("{\"code\":500,\"msg\":\"文件下载失败\"}");
                }
            } catch (IOException ex) {
                ex.printStackTrace();
            }
            return false;
        }
//        try {
//            String fileName = file.getUrl();
//
//            if (StringUtils.isEmpty(fileName)) {
//                throw new ServiceException("文件名为空!");
//            }
//
//            // 提取桶部分
//            int indexOfFirstSlash = fileName.indexOf('/', 1);
//            if (indexOfFirstSlash == -1) {
//                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "文件路径格式错误");
//                return false;
//            }
//
//            String bucket = fileName.substring(1, indexOfFirstSlash);
//
//            // 提取文件后面的路径
//            String filePath = fileName.substring(bucket.length() + 2);

//            GetObjectResponse in = this.minioClient.getObject(GetObjectArgs
//                    .builder()
//                    .bucket(bucket)
//                    .object(filePath)
//                    .build()
//            );
//            ServletOutputStream os = response.getOutputStream();
//            IoUtil.copy(in, os);
//            in.close();
//            os.close();
//            return true;
//        } catch (ErrorResponseException | InsufficientDataException | InternalException | InvalidKeyException | InvalidResponseException | IOException | NoSuchAlgorithmException | ServerException | XmlParserException e) {
//            e.printStackTrace();
//        }
//
//        return false;
    }

    @Override
    public boolean checkFileIsExist(String objectName) {
        if (StringUtils.isEmpty(objectName)) {
            return false;
        }
        String prefix = "/cms-file";
        if (objectName.startsWith(prefix)) {
            objectName = objectName.substring(prefix.length());
        }

        try {
            minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(this.minioConfig.getFileBucketName())
                            .object(objectName)
                            .build()
            );
            return true;
        }  catch (Exception e) {
//            throw new ServiceException("检查文件是否存在异常:" + e.getMessage());
            return  false;
        }
    }

    private String getContentTypeByExtension(String extension) {
        switch (extension) {
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            case "gif":
                return "image/gif";
            case "pdf":
                return "application/pdf";
            default:
                return "application/octet-stream"; // 默认二进制流
        }
    }
}
