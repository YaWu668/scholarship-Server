package com.xk.domain.vo;

import java.util.List;

@lombok.Data
public class ExerciseVo {
    /**
     * 题目选项
     */
    private List<String> arrOptions;
    /**
     * 正确答案: 示例, 0表示A , 1表示B , 2表示C ,  3表示D, 判断题,  0表示对, 1表示错
     */
    private long correct;
    /**
     * 题目类型
     */
    private long questionType;
    /**
     * 题目
     */
    private String textContext;
}
