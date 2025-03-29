package com.xk.pojo.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 成绩批量导入
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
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
