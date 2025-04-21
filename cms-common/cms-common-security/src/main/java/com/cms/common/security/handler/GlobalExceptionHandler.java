package com.cms.common.security.handler;

import com.cms.common.core.enums.HttpStatusResponse;
import com.cms.common.core.exception.InnerAuthException;
import com.cms.common.core.exception.ServiceException;
import com.cms.common.core.exception.auth.NotPermissionException;
import com.cms.common.core.utils.StringUtils;
import com.cms.common.core.web.domain.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 全局异常处理器
 *
 * @author 邓志军
 * @date 2024年5月28日16:21:53
 */
//@RefreshScope
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 配置类中的文件上传上限
//    @Value("${spring.servlet.multipart.max-file-size}")
//    private String maxFileSizeConfig;

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 处理方法参数校验异常
     *
     * @param e 方法参数校验异常对象
     * @return 返回自定义的错误响应对象
     */
    // 该注解指定了要处理的异常类型，即方法参数校验异常。
    @ExceptionHandler(value = MethodArgumentNotValidException.class)
    public Response<String> validationException(MethodArgumentNotValidException e) {
        logger.error("出现了数据校验异常，异常类型为:{}.异常信息为:{}", e.getClass(), e.getMessage());

        // 从特定异常中拿到异常结果集
        BindingResult bindingResult = e.getBindingResult();

        // 从异常结果集中拿到字段校验异常信息
        List<FieldError> fieldErrors = bindingResult.getFieldErrors();

        // 返回异常信息
        int code = HttpStatusResponse.REQUIRED_PARAMETER_MISSING.getCode();
        return Response.error(code, fieldErrors.get(fieldErrors.size() - 1).getDefaultMessage());
    }

    /**
     * 权限码异常
     */
    @ExceptionHandler(NotPermissionException.class)
    public Response<String> handleNotPermissionException(NotPermissionException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        logger.error("请求地址'{}',权限码校验失败'{}'", requestURI, e.getMessage());
        return Response.error(HttpStatus.FORBIDDEN.value(), "没有访问权限!");
    }

    /**
     * 业务异常
     */
    @ExceptionHandler(ServiceException.class)
    public Response<String> handleServiceException(ServiceException e, HttpServletRequest request) {
        logger.error(e.getMessage(), e);
        Integer code = e.getCode();
        return StringUtils.isNotNull(code) ? Response.error(code, e.getMessage()) : Response.error(e.getMessage());
    }

    /**
     * 内部认证异常
     */
    @ExceptionHandler(InnerAuthException.class)
    public Response<String> handleInnerAuthException(InnerAuthException e) {
        return Response.error(e.getMessage());
    }

    /**
     * 上传文件超限异常
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Response<String> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException e) {

        logger.error("文件上传大小超出限制: {}", e.getMessage());
//
//        long maxBytes = parseConfigSize(maxFileSizeConfig);
//        //转换为MB单位
//        double maxMB = maxBytes / (1024.0 * 1024.0);

//        String errorMsg = String.format("文件大小超过限制，最大允许%.2fMB", maxMB);
        String errorMsg = String.format("文件大小超过限制");
        return Response.error(HttpStatus.PAYLOAD_TOO_LARGE.value(), errorMsg);
    }

    // 解析配置文件中的大小值，并返回对应的字节数。
//    private long parseConfigSize(String sizeStr) {
//        //去除空格和转为全大写
//        sizeStr = sizeStr.toUpperCase().replace(" ", "");
//        try {
//            if (sizeStr.endsWith("MB")) {
//                long mb = Long.parseLong(sizeStr.replace("MB", ""));
//                return mb * 1024L * 1024L;
//            }
//            if (sizeStr.endsWith("KB")) {
//                long kb = Long.parseLong(sizeStr.replace("KB", ""));
//                return kb * 1024L;
//            }
//            if (sizeStr.endsWith("GB")) {
//                long gb = Long.parseLong(sizeStr.replace("GB", ""));
//                return gb * 1024L * 1024L * 1024L;
//            }
//            return Long.parseLong(sizeStr);//默认为字节数
//        } catch (NumberFormatException ne) {
//            logger.error("文件大小配置解析失败: {}", sizeStr, ne);
//            return 5 * 1024 * 1024; // 默认返回5MB(springboot默认)
//        }
//    }
}
