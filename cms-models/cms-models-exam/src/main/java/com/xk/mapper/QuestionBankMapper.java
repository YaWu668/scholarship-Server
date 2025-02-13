package com.xk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xk.entity.QuestionBank;
import org.apache.ibatis.annotations.Select;


/**
 * 题库表(QuestionBank)表数据库访问层
 *
 * @author YaWu
 * @since 2024-12-14 23:58:07
 */
public interface QuestionBankMapper extends BaseMapper<QuestionBank> {
    /**
     * 随机获取题目
     */
    @Select("SELECT *  FROM t_question_bank ORDER BY RAND() LIMIT 1")
    QuestionBank getRandomQuestion();
}

