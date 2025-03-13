package com.xk.utils;

import com.cms.common.core.exception.ServiceException;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;

import javax.servlet.http.HttpServletResponse;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Excel导出工具类（JDK1.8兼容版）
 * @author yawu
 */
public class ExcelExportUtils {

    /**
     * 通用导出方法
     * @param dataList 数据集合
     * @param staticFields 固定字段配置（字段名 -> 列标题）
     * @param dynamicField 动态列字段名
     * @param outputStream 输出流
     */
    public static <T> void export(List<T> dataList,
                                 LinkedHashMap<String, String> staticFields,
                                 String dynamicField,
                                 OutputStream outputStream) throws Exception {
        if (dataList == null || dataList.isEmpty()) {
            throw new ServiceException("无数据导出");
        }

        // ==================== 准备阶段 ====================
        // 收集动态列头
        Set<String> dynamicHeaders = new LinkedHashSet<>();
        List<Map<String, Object>> dynamicValues = new ArrayList<>();

        // 2. 预处理动态列数据
        for (T item : dataList) {
            Map<String, Object> dynamicMap = new HashMap<>();

            // 反射获取动态字段值
            Field dynamicFieldRef = getField(item.getClass(), dynamicField);
            dynamicFieldRef.setAccessible(true);
            List<?> dynamicList = (List<?>) dynamicFieldRef.get(item);

            // 遍历动态列表
            for (Object obj : dynamicList) {
                // 假设动态对象包含 getKey() 和 getValue() 方法
                Method keyMethod = obj.getClass().getMethod("getKey");
                Method valueMethod = obj.getClass().getMethod("getValue");

                String key = (String) keyMethod.invoke(obj);
                Object value = valueMethod.invoke(obj);

                dynamicHeaders.add(key);
                dynamicMap.put(key, value);
            }
            dynamicValues.add(dynamicMap);
        }

        // 3. 创建工作簿
        try (Workbook workbook = new XSSFWorkbook()) {
            // 创建标题样式（加粗、14号字体、灰色背景）
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);                      // 加粗
            headerFont.setFontHeightInPoints((short) 14);   // 字号
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);  // 背景填充

            Sheet sheet = workbook.createSheet("Sheet1");


            // 4.==================== 表头创建 ====================
            Row headerRow = sheet.createRow(0);
            int colIndex = 0;

            // 固定列表头（应用样式）
            for (Map.Entry<String, String> entry : staticFields.entrySet()) {
                Cell cell = headerRow.createCell(colIndex++);
                cell.setCellValue(entry.getValue());
                cell.setCellStyle(headerStyle);  // 应用标题样式
            }

            // 动态列表头（应用相同样式）
            List<String> dynamicHeaderList = new ArrayList<>(dynamicHeaders);
            for (String header : dynamicHeaderList) {
                Cell cell = headerRow.createCell(colIndex++);
                cell.setCellValue(header);
                cell.setCellStyle(headerStyle);  // 应用标题样式
            }

            // 5. ==================== 数据填充 ====================
            int rowIndex = 1;
            for (int i = 0; i < dataList.size(); i++) {
                T item = dataList.get(i);
                Row row = sheet.createRow(rowIndex++);
                colIndex = 0;

                // 填充固定列（普通样式）
                for (String fieldName : staticFields.keySet()) {
                    Field field = getField(item.getClass(), fieldName);
                    field.setAccessible(true);
                    Object value = field.get(item);
                    row.createCell(colIndex++).setCellValue(value != null ? value.toString() : "");
                }

                // 填充动态列
                Map<String, Object> dynamicMap = dynamicValues.get(i);
                for (String header : dynamicHeaderList) {
                    Object value = dynamicMap.get(header);
                    Cell cell = row.createCell(colIndex++);
                    if (value != null) {
                        if (value instanceof Number) {
                            cell.setCellValue(((Number) value).doubleValue());
                        } else {
                            cell.setCellValue(value.toString());
                        }
                    }
                }
            }

            // 6. 自动调整列宽
            // ==================== 列宽优化 ====================
            for (int i = 0; i < headerRow.getLastCellNum(); i++) {
                sheet.autoSizeColumn(i);  // 自动列宽
                // 手动设置最小宽度（可选）
                if (sheet.getColumnWidth(i) < 3000) {
                    sheet.setColumnWidth(i, 3000);
                }
            }

            // 7. 写入输出流
            workbook.write(outputStream);
        }catch (Exception e) {
            e.printStackTrace();
            throw e;
        }
    }

    /**
     * 递归获取字段（支持父类字段）
     */
    private static Field getField(Class<?> clazz, String fieldName) throws NoSuchFieldException {
        try {
            return clazz.getDeclaredField(fieldName);
        } catch (NoSuchFieldException e) {
            Class<?> superClass = clazz.getSuperclass();
            if (superClass != null) {
                return getField(superClass, fieldName);
            }
            throw e;
        }
    }

    public static void main(String[] args) throws Exception {
        //准备数据
        List<Student> students = Arrays.asList(
                new Student("1001", "张三", Arrays.asList(
                        new CourseScore("数学", 90),
                        new CourseScore("语文", 85)
                )),
                new Student("1002", "李四", Arrays.asList(
                        new CourseScore("数学", 88),
                        new CourseScore("java", 92)
                ))
        );

        // 准备固定标题,配置固定字段（字段名 -> 列标题）
        LinkedHashMap<String, String> staticFields = new LinkedHashMap<>();
        staticFields.put("id", "学号");
        staticFields.put("name", "姓名");

        try (FileOutputStream fos = new FileOutputStream("students.xlsx")) {
            ExcelExportUtils.export(
                    students,
                    staticFields,
                    "scores",  // 动态列字段名
                    fos
            );
        }
        //流转为Execl文件

    }

    // 模拟数据获取
    private List<Student> getExportData() {
        return Arrays.asList(
                new Student("1001", "张三", Arrays.asList(
                        new CourseScore("数学", 90),
                        new CourseScore("语文", 85)
                )),
                new Student("1002", "李四", Arrays.asList(
                        new CourseScore("数学", 88),
                        new CourseScore("Java", 92)
                ))
        );
    }

    /**
     * SpringBoot的使用案例
     */
    @GetMapping("/students")
    public void exportStudents(HttpServletResponse response) {
        try {
            // 1. 准备数据
            List<Student> students = this.getExportData();

            // 2. 配置固定列
            LinkedHashMap<String, String> staticFields = new LinkedHashMap<>();
            staticFields.put("id", "学号");
            staticFields.put("name", "姓名");

            // 3. 设置响应头
            String fileName = URLEncoder.encode("学生信息表.xlsx", "UTF-8");
            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"" + fileName + "\"");

            // 4. 获取输出流并导出
            ExcelExportUtils.export(
                    students,
                    staticFields,
                    "scores",
                    response.getOutputStream()
            );

        } catch (Exception e) {
            throw new ServiceException("导出失败:"+e.getMessage());
        }
    }
}


class Student {
    // 固定字段
    private String id;
    private String name;

    // 动态字段（需包含getKey()和getValue()方法）
    private List<CourseScore> scores;

    // 构造方法
    public Student(String id, String name, List<CourseScore> scores) {
        this.id = id;
        this.name = name;
        this.scores = scores;
    }

    // getters
    public String getId() { return id; }
    public String getName() { return name; }
    public List<CourseScore> getScores() { return scores; }
}

class CourseScore {
    private String courseName;
    private int score;

    public CourseScore(String courseName, int score) {
        this.courseName = courseName;
        this.score = score;
    }

    // 动态列Key
    public String getKey() {
        return courseName;
    }

    // 动态列Value
    public Integer getValue() {
        return score;
    }
}
