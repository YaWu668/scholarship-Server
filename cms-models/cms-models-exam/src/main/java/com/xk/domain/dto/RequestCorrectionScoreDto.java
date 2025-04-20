package com.xk.domain.dto;

import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.*;
import java.util.List;

/**
 * 申请修改成绩请求的DTO
 */
@Data
public class RequestCorrectionScoreDto {
    @NotNull(message = "申请表ID不能为空")
    private Long applyId;

    @NotBlank(message = "修改说明不能为空")
    @Length(min=5,max = 100, message = "修改说明长度必须介于 5 和 100 之间")
    private String explanation;

    @NotEmpty(message = "图片材料不能为空")
    @Size(min=1,max = 5, message = "图片材料的个数必须必须介于 1 和 5 之间")
    private List<String> imgUrls; // 图片 URL 列表
}
