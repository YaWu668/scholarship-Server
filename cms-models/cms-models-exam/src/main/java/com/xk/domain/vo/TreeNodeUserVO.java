package com.xk.domain.vo;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@lombok.AllArgsConstructor
@NoArgsConstructor
public class TreeNodeUserVO {
    /**
     * 用户ID
     */
    private Long userId;
    /**
     * 用户账号（学号/工号）
     */
    private String userName;
    /**
     * 用户姓名
     */
    private String nickName;
    /**
     * 状态（0正常 1停用）
     */
    private String status;
    /**
     * 所属学院/班级名称
     */
    private String collegeOrClassName;
    /**
     * 用户类型（student/teacher/institute）
     */
    private String userType;
    /**
     * 用户角色列表（多个角色用逗号分隔，例如："管理员,班主任"）
     */
    private String roles;
}
