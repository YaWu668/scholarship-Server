package com.xk.domain.dto;


import com.xk.domain.query.PageQuery;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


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

public class CollegeClassDto extends PageQuery {
    /**
     * 班级的名称, 例如:21612002
     */
    private String collegeName;
    //学院的值(字典值)
//    private Long collegeVlaue;

}
