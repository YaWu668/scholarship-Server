package com.xk.enums;

import com.cms.common.core.exception.ServiceException;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.rmi.ServerException;

/**
 * 申请表状态
 */
@Getter
@AllArgsConstructor
public enum ApplyStatus {
    SCHOOL("-2", "学校"),
    COLLEGE_REJECTED("-1", "学院拒绝"),
    REJECTED("0", "驳回"),
    NOT_APPLIED("1", "未申请"),
    APPLIED("2", "已申请"),
    APPROVED("3", "通过"),
    COLLEGE_REVIEW("4", "学院审核"),
    SCHOOL_REVIEW("5", "学校审核"),
    APPLICATION_SUCCESS("6", "申请成功");

    private final String code;
    private final String description;

    public static ApplyStatus fromCode(String code) {
        for (ApplyStatus status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        throw new ServiceException("奖学金申请表状态解析失败:"+code);
    }
}
