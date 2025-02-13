package com.xk.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 班级表(CollegeClass)详情VO
 *
 * @author YaWu
 * @since 2024-12-22 23:28:30
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SysUserVo {
    //用户id
    private Long userId;
    //用户账号（学号、工号）
    private String userName;
    //姓名
    private String nickName;
    //班级名称
    private String className;
    //学院名称
    private String collegeName;
    //用户状态
    private String status;
    //用户状态名称
    private String statusName;
}
