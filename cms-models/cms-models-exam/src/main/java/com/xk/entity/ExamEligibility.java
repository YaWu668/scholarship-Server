package com.xk.entity;

import java.util.Date;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
/**
 * 考试资格表(ExamEligibility)表实体类
 *
 * @author YaWu
 * @since 2024-12-14 23:59:12
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("t_exam_eligibility")
public class ExamEligibility extends BaseEntity {
    //考试资格表的id
    @TableId
    private Long examEligibilityId;

    //用户表的id
    private Long userId;
    //用户账号, (学生就学号, 老师就是工号)
    private String userName;
    //用户姓名,学生姓名或者教师姓名
    private String nickName;
    //年度表的id
    private Long yearTypeId;
    //年度表的名字
    private String yearTypeName;
}
