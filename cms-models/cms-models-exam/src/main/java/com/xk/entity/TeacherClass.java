package com.xk.entity;


import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.IdType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
/**
 * 老师和班级的关联表(TeacherClass)表实体类
 *
 * @author YaWu
 * @since 2024-12-14 23:54:46
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("t_teacher_class")
public class TeacherClass  {
    //老师的id
    private Long userId;
    //班级的id
    private Long collegeClassId;

}
