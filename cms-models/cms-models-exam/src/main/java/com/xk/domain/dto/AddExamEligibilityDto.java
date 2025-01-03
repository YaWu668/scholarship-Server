package com.xk.domain.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 考试资格Dto类
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AddExamEligibilityDto {
    /**
     * 用户账号
     */
    @NotNull(message = "用户userName不能为空")
    private String userName;
    /**
     * 年度表的id
     */
    @NotNull(message = "年度表ID不能为空")
    @Min(value = 1, message = "年度表ID不能小于1")
    private Long yearTypeId;
}
