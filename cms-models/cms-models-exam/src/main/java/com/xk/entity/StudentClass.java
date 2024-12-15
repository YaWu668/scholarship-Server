package com.xk.entity;


import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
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
@TableName("t_student_class")
public class StudentClass  {
    //学生的id
    private Long userId;
    //班级的id
    private Long collegeClassId;

}
