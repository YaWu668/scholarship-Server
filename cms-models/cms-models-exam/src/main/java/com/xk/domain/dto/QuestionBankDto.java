package com.xk.domain.dto;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.xk.domain.query.PageQuery;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import java.util.Date;

/**
 * 题库表列表查询
 *
 * @author YaWu
 * @since 2024-12-14 23:58:07
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class QuestionBankDto extends PageQuery {
    /**
     * 题目类型: 示例1.单选题 2.多选题 3.判断题
     */
    @Min(value = 1, message = "题目类型错误")
    @Max(value = 3, message = "题目类型错误")
    private Long questionType;
    /**
     * 题目内容
     */
    private String textContext;

}
