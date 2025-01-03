package com.xk.domain.vo;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 考试资格vo
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExamEligibilityVo {
    //考试资格表的id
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
