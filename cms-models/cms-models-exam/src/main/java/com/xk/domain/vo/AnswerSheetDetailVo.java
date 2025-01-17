package com.xk.domain.vo;

import lombok.experimental.Accessors;

import java.util.Map;

/**
 * 答题卡详情VO
 */
@lombok.Data
@Accessors(chain = true)
public class AnswerSheetDetailVo {
    /**
     * 答题卡id
     */
    private Long answerSheetId;
    /**
     * 题目类型: 1.单选题 2.多选题 3.判断题
     */
    private Long questionType;
    /**
     * 学生的答案 单选题[1],多选题[2,3],判断题[0],没有答题就是null
     */
    private int[] studentAnswer;
    /**
     * 正确答案 示例, 0表示A , 1表示B , 2表示C ,  3表示D, 判断题,  0表示对, 1表示错, 存储格式,:单选题[1], 多选题[0, 2, 3], 判断题[0]
     */
    private int[] correct;
    /**
     * 题目内容
     */
    private String textContext;
    /**
     * 题目选修, 使用数组存储 ["A.选项1", "B.选项2","C.选项3", "D.选项4"]
     */
    private Map<String, String> arrOptions;
    /**
     * 学生答案是否正确
     */
    private boolean isAnswerRight;
}
