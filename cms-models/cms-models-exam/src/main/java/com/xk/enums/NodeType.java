package com.xk.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.cms.common.core.exception.ServiceException;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 节点类型枚举
 */
@Getter
@AllArgsConstructor
public enum NodeType {
    COLLEGE('C', "学院"),
    GRADE('Y', "年级"),
    MAJOR('M', "专业"),
    CLASS('G', "班级");
    /**
     * 类型
     */
    @EnumValue
    private final char code;
    /**
     * 描述
     */
    private final String description;

    /**
     * 根据代码获取枚举
     * @param code
     * @return
     */
    public static NodeType fromCode(char code) {
        for (NodeType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new ServiceException("未知的节点类型: " + code);
    }

    public static NodeType fromCode(String code) {
        if (code == null || code.length() != 1) {
            throw new ServiceException("无效的节点类型");
        }
        try {
            return NodeType.fromCode(code.charAt(0));
        } catch (Exception e) {
            throw new ServiceException("无效的节点类型");
        }
    }
}
