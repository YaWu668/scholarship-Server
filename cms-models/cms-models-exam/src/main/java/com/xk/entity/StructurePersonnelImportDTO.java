package com.xk.entity;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

/**
 * 批量绑定学院结果
 */
@Data
public class StructurePersonnelImportDTO {
    @ExcelProperty(value = "工号或者学号", index = 0)
    private String userCode; // 对应 sys_user.user_name

    @ExcelProperty(value = "姓名", index = 1)
    private String nickName;

    @ExcelProperty(value = "学院或者班级", index = 2)
    private String collegeName;
}
