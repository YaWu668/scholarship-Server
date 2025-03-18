package com.xk.utils;

import com.xk.entity.CollegeClass;
import com.xk.mapper.CollegeClassMapper;
import com.xk.pojo.vo.TreeNode;

import java.util.*;
import java.util.stream.Collectors;

public class TreeUtil {

    /**
     * 将平面列表转换为树形结构
     * @param nodes 包含所有节点的平面列表
     * @return 完整的树形结构
     */
    public static List<TreeNode> buildTree(List<CollegeClass> nodes) {
        List<TreeNode> tree = new ArrayList<>();
        Map<Long, TreeNode> nodeMap = new HashMap<>();

        // 创建所有节点并存储到Map
        for (CollegeClass entity : nodes) {
            TreeNode node  = toNodeCollection(entity);
            nodeMap.put(node.getId(), node);
        }

        // 建立父子关系
        for (TreeNode node : nodeMap.values()) {
            if (node.getParentId() == null || node.getParentId() == 0) {
                tree.add(node);
            } else {
                TreeNode parent = nodeMap.get(node.getParentId());
                if (parent != null) {
                    parent.getChildren().add(node);
                }
            }
        }

        // 按类型排序（可选）
        sortTree(tree);

        return tree;
    }

    public static TreeNode toNodeCollection(CollegeClass entity) {
        if (entity == null) {
            return null;
        }
        TreeNode treeNode = new TreeNode();
        treeNode.setId(entity.getCollegeClassId());
        treeNode.setParentId(entity.getParentId());
        treeNode.setType(entity.getType());
        treeNode.setLabel(entity.getCollegeName());
        treeNode.setCreateBy(entity.getCreateBy())
                .setCreateTime(entity.getCreateTime())
                .setUpdateBy(entity.getUpdateBy())
                .setUpdateTime(entity.getUpdateTime());
        return treeNode;
    }

    /**
     * 递归排序树节点（示例按类型排序）
     */
    private static void sortTree(List<TreeNode> nodes) {
        nodes.sort(Comparator.comparing(TreeNode::getType));
        for (TreeNode node : nodes) {
            if (!node.getChildren().isEmpty()) {
                sortTree(node.getChildren());
            }
        }
    }
}
/**
 * Server应用实例
 *
 */
//private final CollegeClassMapper collegeClassMapper;
//
//public List<TreeNode> getUserStructureTree(Long userId) {
//    // 1. 获取用户所有关联节点
//    List<CollegeClassEntity> nodes = new ArrayList<>();
//
//    // 检查是否是学院人员这两个校验不需要
//    if (isInstituteUser(userId)) {
//        nodes.addAll(collegeClassMapper.getInstituteNodes(userId));
//    }
//
//    // 检查是否是教师
//    if (isTeacherUser(userId)) {
//        nodes.addAll(collegeClassMapper.getTeacherNodes(userId));
//    }
//
//    // 2. 去重处理
//    Set<Long> existIds = new HashSet<>();
//    List<CollegeClassEntity> distinctNodes = nodes.stream()
//            .filter(e -> existIds.add(e.getCollegeClassId()))
//            .collect(Collectors.toList());
//
//    // 3. 构建树形结构
//    return TreeUtil.buildTree(distinctNodes);
//}
