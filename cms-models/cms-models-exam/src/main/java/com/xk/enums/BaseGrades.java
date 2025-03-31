package com.xk.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.cms.common.core.exception.ServiceException;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 基础成绩的枚举
 */
@Getter
@AllArgsConstructor
public enum BaseGrades {
    FOUR_LEVEL(1, "4级"),
    AVERAGE_ENGLISH(2, "平均英语成绩"),
    PHYSICAL_TEST(3, "体测"),
    MORAL_SCORE(4, "德育分");

    private final int code;
    private final String description;

    public static BaseGrades fromCode(int code) {
        for (BaseGrades type : BaseGrades.values()) {
            if (type.getCode() == code) {
                return type;
            }
        }
        throw new ServiceException("无效的类型,type:1为4级 type2:平均英语成绩 type3:体测 type4:德育分 ");
    }
}
