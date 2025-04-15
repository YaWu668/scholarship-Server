package com.xk.enums;

import com.cms.common.core.exception.ServiceException;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 审批成绩修改申请动作枚举
 */
@Getter
@AllArgsConstructor
public enum CorrectionScoreApprovalAction {

    PASS("1", "通过"),
    REJECT("0", "拒绝");

    private final String code;
    private final String description;

    public static CorrectionScoreApprovalAction fromCode(String code) {
        for (CorrectionScoreApprovalAction action : values()) {
            if (action.code.equals(code)) {
                return action;
            }
        }
        throw new ServiceException("无效的审批动作: " + code);
    }
}
