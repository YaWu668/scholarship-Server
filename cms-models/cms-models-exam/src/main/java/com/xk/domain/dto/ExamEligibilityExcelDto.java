package com.xk.domain.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 考试资格ExcelDto类
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExamEligibilityExcelDto {
    //用户账号, (学生就学号, 老师就是工号)
    @ExcelProperty(value = "学生学号", index = 0)
    private String userName;
    //用户姓名
    @ExcelProperty(value = "学生姓名", index = 1)
    private String nickName;
}
