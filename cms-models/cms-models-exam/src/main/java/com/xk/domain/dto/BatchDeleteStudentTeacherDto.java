package com.xk.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 批量班级删除学生或者老师DTO
 *
 * @author YaWu
 * @since 2024-12-14 23:54:32
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
public class BatchDeleteStudentTeacherDto {
    //班级的id
    private Long collegeClassId;
    //是否为学生
    private Integer isStudent;
    //用户id
    private List<Long> userIds;
}
