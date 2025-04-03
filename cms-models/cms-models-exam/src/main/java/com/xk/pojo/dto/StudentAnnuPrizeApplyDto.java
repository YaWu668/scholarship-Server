package com.xk.pojo.dto;


import com.xk.domain.query.PageQuery;

/**
 * 根据年度id获取学生当中自己的申请表
 */
@lombok.Data
public class StudentAnnuPrizeApplyDto extends PageQuery {
    /**
     * 评奖年度id
     */
    private Long annuPrizeId;
}
