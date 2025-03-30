package com.xk.pojo.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;
/**
 * 成绩批量导入
 */
@Data
public class ScoresImportDto {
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
     * 分数
     */
    @ExcelProperty(value = "分数", index = 2)
    private String score;

}
