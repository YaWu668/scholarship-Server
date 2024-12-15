package com.xk.domain.dto;

import java.util.List;

/**
 *题目
 */
@lombok.Data
public class Topic {
    /**
     * 选项
     */
    private List<String> arrOptions;
    /**
     * 题目内容
     */
    private String textContext;
}
