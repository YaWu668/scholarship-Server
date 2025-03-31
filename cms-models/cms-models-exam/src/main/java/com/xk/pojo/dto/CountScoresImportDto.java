package com.xk.pojo.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;


/**
 * 导入成绩(计算学分积)
 */
@Data
public class CountScoresImportDto {
    /**
     * 学号
     */
    @ExcelProperty(value = "学号", index = 0)
    private String userName;
    /**
     * 姓名
     */
    @ExcelProperty(value = "姓名", index = 1)
    private String nickName;
    /**
     * 学期
     */
    @ExcelProperty(value = "学期", index = 2)
    private String semester;
    /**
     * 课程名称
     */
    @ExcelProperty(value = "课程名称", index = 3)
    private String courseName;
    /**
     * 分数 不及格:45 及格:65 中:75 良:85 优:95
     */
    @ExcelProperty(value = "分数", index = 4)
    private String scores;
    /**
     * 学分
     */
    @ExcelProperty(value = "学分", index = 5)
    private String credits;
    /**
     * 成绩类别
     */
    @ExcelProperty(value = "成绩类别", index = 6)
    private String gradeCategory;
    /**
     * 是否计算学分绩(N代表:不计算,Y代表:计算,不填留空默认为Y)
     */
    @ExcelProperty(value = "是否计算学分绩(N代表:不计算,Y代表:计算,不填留空默认为Y)", index = 7)
    private String isCreditCredits;
}
