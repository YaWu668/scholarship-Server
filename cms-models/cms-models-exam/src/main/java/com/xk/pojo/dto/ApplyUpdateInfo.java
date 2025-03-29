package com.xk.pojo.dto;

import lombok.Data;

/**
 * 用于保存申请表更新信息的辅助类，仅包含更新所需的字段
 */
@Data
public class ApplyUpdateInfo {
    private Long annuPrizeId;
    private Long studnetUserId;
    private String englishLevelFour;
}
