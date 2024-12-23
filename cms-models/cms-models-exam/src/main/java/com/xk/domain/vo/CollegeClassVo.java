package com.xk.domain.vo;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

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
public class CollegeClassVo {
    //班级表的id
    private Long collegeClassId;
    //班级的名称, 例如:21612002
    private String collegeName;
    //学院的值(字典值)
    private Long collegeVlaue;
    //创建时间
    private String createTime;

}
