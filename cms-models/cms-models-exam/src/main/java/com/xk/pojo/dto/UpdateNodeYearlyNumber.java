package com.xk.pojo.dto;

import lombok.experimental.Accessors;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

/**
 * 修改节点年度人数
 */
@lombok.Data
@Accessors(chain = true)
public class UpdateNodeYearlyNumber {
    /**
     *年度人数的id
     */
    @NotNull(message = "年度人数的id不能为空")
    @Min(value = 1,message = "年度人数的id不能小于1")
    private Long annuHeadCountId;
    /**
     * 设置获奖总人数(人工设定名额)
     */
    @NotNull(message = "设置获奖总人数(人工设定名额)不能为空")
    @Min(value = 1,message = "设置获奖总人数(人工设定名额)不能小于1")
    private Long winningTotal;
}
