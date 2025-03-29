package com.xk.pojo.dto;

import lombok.Data;

/**
 * 用于批量更新申请表4级成绩的DTO
 */
@Data
public class PrizeApplyUpdateDto {
    // 学生表的用户id
    private Long studentUserId;
    // 评奖年度id
    private Long annuPrizeId;
    // 最新最高的英语4级成绩
    private String englishLevelFour;
}
