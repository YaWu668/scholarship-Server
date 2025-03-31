package com.xk.enums;
import com.baomidou.mybatisplus.annotation.EnumValue;
import com.cms.common.core.exception.ServiceException;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Value;

/**
 * 成绩类别 只有<正考>参与计算
 */
@Getter
@AllArgsConstructor
public enum GradeCategory {

    /**
     * 正考
     */
    ZK( true, "正考"),
    /**
     * 补课
     */
    BK( false, "补考"),
    /**
     * 重考
     */
    RK( false, "重考"),
    /**
     * 其他
     */
    QT( false, "其他");


    /**
     * 是否参加计算
     */
    @EnumValue
    private final boolean code;
    /**
     * 描述
     */
    private final String description;

    /**
     * 根据描述获取枚举,没有匹配到默认返回其他
     * @param description
     * @return
     */
    public static GradeCategory fromCode(String description) {
        for(GradeCategory gradeCategory :values()){
            if(gradeCategory.description.equals(description)){
                return gradeCategory;
            }
        }
        return GradeCategory.QT;
    }
}
