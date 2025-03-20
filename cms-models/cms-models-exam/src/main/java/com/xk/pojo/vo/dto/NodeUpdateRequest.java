package com.xk.pojo.vo.dto;

import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;

/**
 * 修改节点
 */
@Data
@lombok.experimental.Accessors(chain = true)
public class NodeUpdateRequest {
    /**
     * 节点ID
     */
    @NotNull(message = "节点ID不能为空")
    @Min(value = 1, message = "节点ID不能小于1")
    private Long nodeId;

    /**
     * 父节点ID
     */
    @Length(min = 3, max = 20, message = "节点名称长度在3-20位之间")
    @NotBlank(message = "节点名称不能为空")
    private String collegeName;
}
