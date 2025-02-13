package com.xk.domain.vo;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 班级表(CollegeClass)详情VO
 *
 * @author YaWu
 * @since 2024-12-22 23:28:30
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CollegeClassDetailVo {
    //班级表的id
    private Long collegeClassId;
    //班级的名称, 例如:21612002
    private String collegeName;
    //老师列表分页
    private Page<SysUserVo> teachers;
    //老师列表分页
    private Page<SysUserVo> students;
}
