package com.xk.pojo.vo.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;

/**
 * 创建节点
 */
@Data
public class NodeCreateRequest {
    @NotNull(message = "父节点ID不能为空")
    private Long parentId;

    @NotBlank(message = "节点类型不能为空")
    @Pattern(regexp = "[CYMGF]", message = "无效的节点类型")
    private String type;

    @NotBlank(message = "节点名称不能为空")
    private String collegeName;
}
