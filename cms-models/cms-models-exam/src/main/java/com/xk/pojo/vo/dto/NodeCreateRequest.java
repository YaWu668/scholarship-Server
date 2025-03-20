package com.xk.pojo.vo.dto;

import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;

/**
 * 创建节点
 */
@Data
public class NodeCreateRequest {
    /**
     * 父节点ID
     */
    @NotNull(message = "父节点ID不能为空")
    private Long parentId;
    /**
     * 节点类型 : C-学院 Y-专业 M-班级 G-组别 F-分组
     */
    @NotBlank(message = "节点类型不能为空")
    @Pattern(regexp = "[CYMGF]", message = "无效的节点类型")
    private String type;
    /**
     * 节点名称,最段是3位 最多20位
     */
    @Length(min = 3, max = 20, message = "节点名称长度在3-20位之间")
    @NotBlank(message = "节点名称不能为空")
    private String collegeName;
}
