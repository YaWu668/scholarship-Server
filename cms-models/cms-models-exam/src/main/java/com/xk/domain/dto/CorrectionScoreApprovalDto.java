package com.xk.domain.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 审批成绩修改申请Dto
 */
@Data
public class CorrectionScoreApprovalDto {
    @NotNull(message = "申请表ID不能为空")
    private Long applyId;

    @NotBlank(message = "审批结果不能为空")
    private String action; // 接收"1"或"0"（通过/拒绝）

    private String remark; // 审批备注（可选,有默认值）
}
