package com.xk.enums;

import com.cms.common.core.exception.ServiceException;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 申请表的申请修改成绩的流程状态
 */
@Getter
@AllArgsConstructor
public enum IsUpdateGradeStatus {
    APPLICATION_FAILED("0", "申请失败"),//辅导员拒绝后2->0(可以重复申请)
    NOT_APPLIED("1", "没有申请"),//默认值
    HAS_APPLICATION("2", "已有申请"),//学生申请后1->2/0->2
    APPLICATION_SUCCESS("3", "申请成功");//辅导员通过后2->3

    private final String code;
    private final String description;

    // 根据状态码获取枚举值
    public static IsUpdateGradeStatus fromCode(String code) {
        for (IsUpdateGradeStatus status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        throw new ServiceException("奖学金申请表状态解析失败:"+code);
    }
    
}
