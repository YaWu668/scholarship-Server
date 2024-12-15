package com.xk.domain.dto;

import lombok.experimental.Accessors;

import java.util.List;

/**
 * 考试试卷DTO
 */
@lombok.Data
@Accessors(chain = true)
public class TestPaperingDto {
    /**
     * 考试总时间90分钟
     */
    private Long duration;
    /**
     * 判断题
     */
    private List<Topic> ifQuestions;
    /**
     * 多选题
     */
    private List<Topic> multipleChoice;
    /**
     * 总分数
     */
    private Long settingTotalPoints;
    /**
     * 单选题
     */
    private List<Topic> singleChoice;
}
