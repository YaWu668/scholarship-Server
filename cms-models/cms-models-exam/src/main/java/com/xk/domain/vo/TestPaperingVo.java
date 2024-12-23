package com.xk.domain.vo;

import com.xk.domain.dto.Topic;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 考试试卷DTO
 */
@lombok.Data
@Accessors(chain = true)
public class TestPaperingVo {
    /**
     * 考试总时间90分钟
     */
    private Long duration;
    /**
     * 试卷id
     */
    private Long testPaperId;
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
