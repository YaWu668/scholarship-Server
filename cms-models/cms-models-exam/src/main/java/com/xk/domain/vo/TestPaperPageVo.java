package com.xk.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * 考试试卷分页查询结果VO
 */
@lombok.Data
@Accessors(chain = true)
public class TestPaperPageVo {
    //试卷表的id
    private Long testPaperId;
    //年度
    private Long yearTypeId;
    //年度名称
    private String yearTypeName;
    //学生的id
    private Long userId;
    //考试的生的名字,冗余字段
    private String nickName;
    //用户账号, (学生就学号, 老师就是工号),冗余字段
    private String userName;
    //学生的考试分数,没有数据说明没有提交, 定时任务来刷新
    private Double totalPoints;
    //这次考试设置试卷总分数, 例如100
    private Long settingTotalPoints;
    //是否合格, 1表示合格 0表示不合格 , -1表示未提交结算
    private Long isPass;
    //考试开始时间
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date beginTime;
    //考试结束时间, 提交试卷相差5秒也可以提交, 预防网络
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;
}
