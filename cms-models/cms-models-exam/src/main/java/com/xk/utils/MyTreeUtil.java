package com.xk.utils;

import com.xk.entity.CollegeClass;
import com.xk.enums.NodeType;
import com.xk.mapper.CollegeClassMapper;
import com.xk.pojo.vo.TreeNode;

import java.util.*;
import java.util.stream.Collectors;

public class MyTreeUtil {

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




    /**
     * 根据父节点和目标节点类型，查找所有匹配类型的子节点
     *
     * @param parentNode 父节点（作为遍历的起点，不检查自身类型）
     * @param targetType 目标节点类型
     * @return 匹配的节点集合，若无匹配返回空集合
     */
    public static List<TreeNode> findNodesByType(TreeNode parentNode, NodeType targetType) {
        List<TreeNode> result = new ArrayList<>();
        if (parentNode == null || targetType == null) {
            return result;
        }
        String targetTypeStr = String.valueOf(targetType.getCode());
        // 遍历父节点的直接子节点
        for (TreeNode child : parentNode.getChildren()) {
            collectMatchingNodes(child, targetTypeStr, result);
        }
        return result;
    }

    /**
     * 递归收集匹配类型的节点（回溯算法的深度优先实现）
     *
     * @param currentNode 当前遍历的节点
     * @param targetType  目标类型字符串表示（如 "C"）
     * @param result      结果集合
     */
    private static void collectMatchingNodes(TreeNode currentNode, String targetType, List<TreeNode> result) {
        // 检查当前节点类型是否匹配（处理null情况）
        if (currentNode.getType() != null && currentNode.getType().equals(targetType)) {
            result.add(currentNode);
        }
        // 递归处理所有子节点
        for (TreeNode child : currentNode.getChildren()) {
            collectMatchingNodes(child, targetType, result);
        }
    }

    /**
     * 查找目标类型节点的优化实现（迭代+字符比对）
     *
     * @param parentNode 遍历起点（不检查自身）
     * @param targetType 目标节点类型
     * @return 匹配节点集合（可能为空）
     */
    public static List<TreeNode> findNodesByTypeOptimized(TreeNode parentNode, NodeType targetType) {
        List<TreeNode> result = new ArrayList<>();
        if (parentNode == null || targetType == null) return result;

        final char targetChar = targetType.getCode();
        Deque<TreeNode> stack = new ArrayDeque<>();

        // 初始化栈：仅处理子节点，不检查父节点自身
        parentNode.getChildren().forEach(stack::push);

        while (!stack.isEmpty()) {
            TreeNode node = stack.pop();

            // 字符比对优化：避免字符串创建与equals操作
            if (isTypeMatch(node.getType(), targetChar)) {
                result.add(node);
            }

            // 子节点逆序入栈（保持与原递归相同的遍历顺序）
            for (int i = node.getChildren().size() - 1; i >= 0; i--) {
                stack.push(node.getChildren().get(i));
            }
        }
        return result;
    }

    /**
     * 类型比对优化方法
     */
    private static boolean isTypeMatch(String nodeType, char targetChar) {
        return nodeType != null
                && nodeType.length() == 1
                && nodeType.charAt(0) == targetChar;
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
