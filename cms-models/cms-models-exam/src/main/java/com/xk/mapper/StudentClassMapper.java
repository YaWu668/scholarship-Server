package com.xk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xk.entity.StudentClass;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;


/**
 * 学生和班级的关联表(StudentClass)表数据库访问层
 *
 * @author YaWu
 * @since 2024-12-14 23:57:07
 */
public interface StudentClassMapper extends BaseMapper<StudentClass> {
    /**
     * 根据班级id查询班级人数
     * @param classId
     * @return
     */
    @Select("SELECT COUNT(*) FROM t_student_class WHERE college_class_id = #{classId}")
    int countByClassId(@Param("classId") Long classId);
}

