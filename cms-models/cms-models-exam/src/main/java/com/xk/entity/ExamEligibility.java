package com.xk.entity;

import java.util.Date;

import java.io.Serializable;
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
public class ExamEligibility  {
    //考试资格表的id
    @TableId
    private Long examEligibilityId;

    //用户表的id
    private Long userId;
    //年度表的id
    private Long yearTypeId;
    //创建时间
    private Date createTime;
    //创建人的用户id
    private Long createBy;
    //更新时间有数据修改会自动更新
    private Date updateTime;



}
