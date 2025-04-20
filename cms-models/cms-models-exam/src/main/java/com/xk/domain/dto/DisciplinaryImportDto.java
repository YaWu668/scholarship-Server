package com.xk.domain.dto;

/**
 *违纪情况的批量导入Dto
 */
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

    /**
     *  违纪记录导入
    **/
@Data
public class DisciplinaryImportDto {

    /**
     * 学号
     */
    @ExcelProperty(value = "学号", index = 0)
    private Long userId;

    /**
     * 姓名
     */
    @ExcelProperty(value = "姓名", index = 1)
    private String nickName;

    /**
     * 违纪情况
     */
    @ExcelProperty(value = "违纪情况", index = 2)
    private String disciplinary;
}
