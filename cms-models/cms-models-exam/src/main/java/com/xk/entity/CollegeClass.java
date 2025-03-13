package com.xk.entity;

import java.util.Date;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 班级表(CollegeClass)表实体类
 *
 * @author YaWu
 * @since 2024-12-22 23:28:30
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("t_college_class")
public class CollegeClass extends BaseEntity{
    /**
     * 节点ID (班级表的id)
     */
    @TableId(type = IdType.AUTO)
    private Long collegeClassId;

    /**
     * 父节点ID
     */
    private Long parentId;

    /**
     * 节点类型 (C: 学院, M: 专业, Y: 年级, G: 班级)
     */
    private String type;

    /**
     * 节点名称 (原班级名称)
     */
    private String collegeName;


}
