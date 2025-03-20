package com.xk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xk.entity.TeacherClass;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;


/**
 * 老师和班级的关联表(TeacherClass)表数据库访问层
 *
 * @author YaWu
 * @since 2024-12-14 23:54:46
 */
public interface TeacherClassMapper extends BaseMapper<TeacherClass> {
    /**
     * 根据班级id查询班级人数
     * @param classId
     * @return
     */
    @Select("SELECT COUNT(*) FROM t_teacher_class WHERE college_class_id = #{classId}")
    int countByClassId(@Param("classId") Long classId);
}

