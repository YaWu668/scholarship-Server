package com.xk.domain.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 申请修改成绩请求的DTO
 */
@Data
public class RequestCorrectionScoreDto {
    @NotNull(message = "申请表ID不能为空")
    private Long applyId;

    @NotBlank(message = "修改说明不能为空")
    private String explanation;

    @NotEmpty(message = "至少需要一张材料图片")
    private List<String> imgUrls; // 图片 URL 列表
}
