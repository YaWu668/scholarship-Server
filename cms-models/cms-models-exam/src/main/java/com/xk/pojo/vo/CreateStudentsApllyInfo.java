package com.xk.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 根据年级id查出来的学生信息
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
public class CreateStudentsApllyInfo {
    /**
     * 学生ID
     */
    private Long studentId;
    /**
     * 班级ID
     */
    private Long classId;
    /**
     * 专业ID
     */
    private Long majorId;
}
