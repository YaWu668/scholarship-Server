package com.xk.entity;

import java.util.Date;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 题库表(QuestionBank)表实体类
 *
 * @author YaWu
 * @since 2024-12-14 23:58:07
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("t_question_bank")
public class QuestionBank  {
    //题库id
    @TableId
    private Long questionBankId;

    //题目类型: 示例1.单选题 2.多选题 3.判断题
    private Long questionType;
    //正确答案 示例, 0表示A , 1表示B , 2表示C ,  3表示D, 判断题,  0表示对, 1表示错, 存储格式,:单选题[1], 多选题[0, 2, 3], 判断题[0]
    private String correct;
    //题目内容
    private String textContext;
    //题目选修, 使用数组存储 ["A.选项1", "B.选项2","C.选项3", "D.选项4"]
    private String arrOptions;
    //创建时间
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;
    //创建人的用户id
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;
    //更新时间有数据修改会自动更新
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;
    //删除标志（0代表存在 1代表删除）
    @TableLogic(value = "0", delval = "1")
    private String delFlag;



}
