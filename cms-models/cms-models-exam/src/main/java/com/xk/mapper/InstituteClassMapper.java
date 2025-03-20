package com.xk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xk.entity.InstituteClass;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;


/**
 * 学院人和学院的关系表(InstituteClass)表数据库访问层
 *
 * @author yawu
 * @since 2025-03-14 21:45:05
 */
public interface InstituteClassMapper extends BaseMapper<InstituteClass> {
    /**
     * 根据学院id查询学院人数
     * @param collegeId
     * @return
     */
    @Select("SELECT COUNT(*) FROM t_institute_class WHERE college_class_id = #{collegeId}")
    int countByCollegeId(@Param("collegeId") Long collegeId);
}

