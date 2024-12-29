package com.xk.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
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
    @NotNull(message = "角班级的id不能为空")
    private Long collegeClassId;
    //是否为学生
    @NotNull(message = "是否为学生不能为空，0学生，1老师")
    private Integer isStudent;
    //用户id
    @NotNull(message = "用户id不能为空")
    @NotEmpty(message = "用户id不能为空")
    private List<Long> userIds;
}
