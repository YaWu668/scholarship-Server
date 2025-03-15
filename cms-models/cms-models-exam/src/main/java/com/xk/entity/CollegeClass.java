package com.xk.entity;

import java.util.Date;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 班级表(新名字:学校层结构级表)
 *
 * @author YaWu
 * @since 2024-12-22 23:28:30
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("t_college_class")
public class CollegeClass extends BaseEntity implements Serializable{
    private static final long serialVersionUID = 1L;
    /**
     * 班级表的id(新名字:节点ID)
     */
    @TableId(type = IdType.AUTO)
    private Long collegeClassId;

    /**
     * 父节点ID
     */
    private Long parentId;

    /**
     * 节点类型( C表示:学院   Y表示:年级 M表示:专业 G表示:班级)
     */
    private String type;

    /**
     * 班级的名称, (新名称:节点名称)
     */
    private String collegeName;
    /**
     * 删除标志(0表示:未删除  1表示:已删除)
     */
    @TableLogic(value = "0", delval = "1")
    private String delFlag;




}
