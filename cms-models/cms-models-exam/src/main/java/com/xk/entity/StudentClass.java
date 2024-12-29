package com.xk.entity;


import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 学生和班级的关联表(StudentClass)表实体类
 *
 * @author YaWu
 * @since 2024-12-14 23:57:07
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@TableName("t_student_class")
public class StudentClass  {
    //学生的id
    private Long userId;
    //班级的id
    private Long collegeClassId;

}
