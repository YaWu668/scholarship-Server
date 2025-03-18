package com.xk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xk.entity.CollegeClass;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;


/**
 * 班级表(CollegeClass)表数据库访问层
 *
 * @author YaWu
 * @since 2024-12-14 23:59:51
 */
public interface CollegeClassMapper extends BaseMapper<CollegeClass> {

    /**
     * 根据用户Id从老师组获取关联班级及其所有父级路径
     */
    @Select("WITH RECURSIVE teacher_cte AS (\n" +
            "    SELECT *\n" +
            "    FROM t_college_class\n" +
            "    WHERE college_class_id IN (\n" +
            "        SELECT college_class_id \n" +
            "        FROM t_teacher_class \n" +
            "        WHERE user_id = #{userId}\n" +
            "    )\n" +
            "    UNION ALL\n" +
            "    SELECT c.*\n" +
            "    FROM t_college_class c\n" +
            "    INNER JOIN teacher_cte t ON c.college_class_id = t.parent_id\n" +
            "    WHERE c.del_flag = 0 \n"+
            ")\n" +
            "SELECT DISTINCT * FROM teacher_cte;")
    List<CollegeClass> getTeacherLinkNodeByUserId(Long userId);

    /**
     * 根据用户id从学院组获取关联班级及其所有父级路径
     */
    @Select("WITH RECURSIVE institute_cte AS (\n" +
            "    SELECT *\n" +
            "    FROM t_college_class\n" +
            "    WHERE college_class_id IN (\n" +
            "        SELECT college_class_id \n" +
            "        FROM t_institute_class \n" +
            "        WHERE user_id = #{userId}\n" +
            "    )\n" +
            "    UNION ALL\n" +
            "    SELECT c.*\n" +
            "    FROM t_college_class c\n" +
            "    INNER JOIN institute_cte i ON c.parent_id = i.college_class_id\n" +
            "    WHERE c.del_flag = 0 \n"+
            ")\n" +
            "SELECT DISTINCT * FROM institute_cte;")
    List<CollegeClass> getInstituteLinkNodeByUserId(Long userId);


    /**
     * 根据老师id和学生id集合查询，哪些学生属于老师的班级
     * @param teacherId 老师的id
     * @param studentIds 需要查询的学生id集合
     * @return 已经绑定的学生id集合
     */
    @Select("<script> " +
            "SELECT DISTINCT sc.user_id " +
            "FROM t_teacher_class tc " +
            "JOIN t_student_class sc ON tc.college_class_id = sc.college_class_id " +
            "WHERE tc.user_id = #{teacherId} " +
            "AND sc.user_id IN " +
            "<foreach collection='studentIds' item='id' open='(' separator=',' close=')'> " +
            "#{id} " +
            "</foreach> " +
            "</script>")
    List<Long> getStudentIdsByTeacherIdAndStudentIds(@Param("teacherId") Long teacherId, @Param("studentIds") Collection<Long> studentIds);


    /**
     * 节点传入节点是否存在子节点
     * @param nodeId 要节点是否存在子节点的节点id
     * @return 存在子节点返回1，否则返回0
     */
    @Select("SELECT COUNT(*) FROM t_college_class WHERE parent_id = #{nodeId}")
    int countChildrenByParentId(@Param("nodeId") Long nodeId);

    /**
     * 删除节点
     * @param nodeId 节点id
     * @return 删除成功返回1，否则返回0
     */
    @Delete("DELETE FROM t_college_class WHERE college_class_id = #{nodeId}")
    int deleteById(@Param("nodeId") Long nodeId);
    /**
     * 获取全部节点
     * @return
     */
    @Select("SELECT * FROM t_college_class WHERE del_flag = 0")
    List<CollegeClass> getALLNode();
}

