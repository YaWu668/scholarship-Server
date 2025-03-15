package com.xk.pojo.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class TreeNode {
    /**
     * 当前节点id
     */
    private Long id;
    /**
     * 当前节点父节点id
     */
    private Long parentId;
    /**
     * 当前节点名称
     */
    private String label;
    /**
     * 当前节点类型  C表示:学院   Y表示:年级 M表示:专业 G表示:班级
     */
    private String type;
    /**
     * 当前节点子节点
     */
    private List<TreeNode> children = new ArrayList<>();
}
