package com.xk.entity;

import java.util.Date;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
/**
 * 班级表(CollegeClass)表实体类
 *
 * @author YaWu
 * @since 2024-12-22 23:28:30
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("t_college_class")
public class CollegeClass  {
    //班级表的id
    @TableId
    private Long collegeClassId;

    //班级的名称, 例如:21612002
    private String collegeName;
    //学院的值(字典值)
    private Long collegeVlaue;
    //创建时间
    private Date createTime;
    //创建人的用户id
    private Long createBy;
    //更新时间有数据修改会自动更新
    private Date updateTime;



}
