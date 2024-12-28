package com.xk.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 考试试卷详情VO
 */
@lombok.Data
@Accessors(chain = true)
public class TestPaperDetailVo {
    /**
     * 试卷表的id
     */
    private Long testPaperId;
    /**
     * 用户的id
     */
    private Long userId;
    /**
     * 用户的姓名,冗余字段
     */
    private String nickName;
    /**
     * 用户账号, (学生就学号, 老师就是工号),冗余字段
     */
    private String userName;
    /**
     * 年度id
     */
    private Long yearTypeId;
    /**
     * 年度名称
     */
    private String yearTypeName;
    /**
     * 考试总时间
     */
    private Long duration;
    /**
     * 考试总分
     */
    private Long settingTotalPoints;
    /**
     * 总得分
     */
    private Double totalPoints;
    /**
     * 合格分数百分比
     */
    private Long passTotal;
    /**
     * 最后提交时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endSubmitTime;
    /**
     * 是否合格，1合格，0不合格，-1表示未提交结算
     */
    private Long isPass;
    /**
     * 单选题分数占比
     */
    private Long singleChoicePointPercent;
    /**
     * 多选题分数占比
     */
    private Long multipleChoicePointPercent;
    /**
     * 判断题分数占比
     */
    private Long ifQuestionPointPercent;
    /**
     * 单选题数量
     */
    private Long singleChoiceNum;
    /**
     * 多选题数量
     */
    private Long multipleChoiceNum;
    /**
     * 判断题数量
     */
    private Long ifQuestionNum;
    /**
     * 判断题
     */
    private List<AnswerSheetDetailVo> ifQuestions = new ArrayList<>();
    /**
     * 多选题
     */
    private List<AnswerSheetDetailVo> multipleChoice = new ArrayList<>();
    /**
     * 单选题
     */
    private List<AnswerSheetDetailVo> singleChoice = new ArrayList<>();
}
