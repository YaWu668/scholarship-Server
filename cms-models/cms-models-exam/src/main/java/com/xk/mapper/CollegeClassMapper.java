package com.xk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cms.system.api.domain.pojo.SysUser;
import com.xk.domain.vo.TreeNodeUserVO;
import com.xk.entity.CollegeClass;
import com.xk.pojo.CreateStudentsApllyInfo;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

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
     * 获取某个节点的顶级父节点（学院）
     *
     * @param nodeId 传入的节点 ID
     * @return 学院节点信息
     */
    @Select("   WITH RECURSIVE college_hierarchy AS (\n" +
            "            SELECT college_class_id, parent_id, college_name, type\n" +
            "            FROM t_college_class\n" +
            "            WHERE college_class_id = #{nodeId}\n" +
            "            UNION ALL\n" +
            "            SELECT c.college_class_id, c.parent_id, c.college_name, c.type\n" +
            "            FROM t_college_class c\n" +
            "            INNER JOIN college_hierarchy ch ON c.college_class_id = ch.parent_id\n" +
            "        )\n" +
            "        SELECT college_class_id, college_name \n" +
            "        FROM college_hierarchy\n" +
            "        WHERE type = 'C'")
    CollegeClass getTopLevelCollege(@Param("nodeId") Long nodeId);

    /**
     * 无分页查询学校结构查询用户
     * @param userName
     * @param nickName
     * @return
     */
    @Select(
            "<script>" +
                    "SELECT * FROM (" +
                    // 学生查询
                    "  SELECT " +
                    "    u.user_id, " +
                    "    u.user_name, " +
                    "    u.nick_name, " +
                    "    u.status, " +
                    "    cc.college_name AS college_or_class_name, " +
                    "    'student' AS user_type, " +
                    "    GROUP_CONCAT(DISTINCT r.role_name ORDER BY r.role_sort SEPARATOR ', ') AS roles " +
                    "  FROM sys_user u " +
                    "  JOIN t_student_class sc ON u.user_id = sc.user_id " +
                    "  JOIN t_college_class cc ON sc.college_class_id = cc.college_class_id " +
                    "  JOIN sys_user_role ur ON u.user_id = ur.user_id " +
                    "  JOIN sys_role r ON ur.role_id = r.role_id AND r.status = '0' AND r.del_flag = '0' " +
                    "  WHERE cc.type = 'G' AND u.status = '0' " +
                    "    <if test='userName != null and userName != \"\"'> AND u.user_name LIKE CONCAT('%', #{userName}, '%') </if> " +
                    "    <if test='nickName != null and nickName != \"\"'> AND u.nick_name LIKE CONCAT('%', #{nickName}, '%') </if> " +
                    "  GROUP BY u.user_id " +
                    "  UNION ALL " +
                    // 教师查询
                    "  SELECT " +
                    "    u.user_id, " +
                    "    u.user_name, " +
                    "    u.nick_name, " +
                    "    u.status, " +
                    "    cc.college_name AS college_or_class_name, " +
                    "    'teacher' AS user_type, " +
                    "    GROUP_CONCAT(DISTINCT r.role_name ORDER BY r.role_sort SEPARATOR ', ') AS roles " +
                    "  FROM sys_user u " +
                    "  JOIN t_teacher_class tc ON u.user_id = tc.user_id " +
                    "  JOIN t_college_class cc ON tc.college_class_id = cc.college_class_id " +
                    "  JOIN sys_user_role ur ON u.user_id = ur.user_id " +
                    "  JOIN sys_role r ON ur.role_id = r.role_id AND r.status = '0' AND r.del_flag = '0' " +
                    "  WHERE cc.type = 'G' AND u.status = '0' " +
                    "    <if test='userName != null and userName != \"\"'> AND u.user_name LIKE CONCAT('%', #{userName}, '%') </if> " +
                    "    <if test='nickName != null and nickName != \"\"'> AND u.nick_name LIKE CONCAT('%', #{nickName}, '%') </if> " +
                    "  GROUP BY u.user_id " +
                    "  UNION ALL " +
                    // 学院人员查询
                    "  SELECT " +
                    "    u.user_id, " +
                    "    u.user_name, " +
                    "    u.nick_name, " +
                    "    u.status, " +
                    "    cc.college_name AS college_or_class_name, " +
                    "    'institute' AS user_type, " +
                    "    GROUP_CONCAT(DISTINCT r.role_name ORDER BY r.role_sort SEPARATOR ', ') AS roles " +
                    "  FROM sys_user u " +
                    "  JOIN t_institute_class ic ON u.user_id = ic.user_id " +
                    "  JOIN t_college_class cc ON ic.college_class_id = cc.college_class_id " +
                    "  JOIN sys_user_role ur ON u.user_id = ur.user_id " +
                    "  JOIN sys_role r ON ur.role_id = r.role_id AND r.status = '0' AND r.del_flag = '0' " +
                    "  WHERE cc.type = 'C' AND u.status = '0' " +
                    "    <if test='userName != null and userName != \"\"'> AND u.user_name LIKE CONCAT('%', #{userName}, '%') </if> " +
                    "    <if test='nickName != null and nickName != \"\"'> AND u.nick_name LIKE CONCAT('%', #{nickName}, '%') </if> " +
                    "  GROUP BY u.user_id " +
                    ") AS combined_results" +
                    "</script>"
    )
    List<TreeNodeUserVO> searchUsers(
            @Param("userName") String userName,
            @Param("nickName") String nickName
    );

    /**
     * 分页查询用户
     * @param userName 账号
     * @param nickName 姓名
     * @return
     */
    @Select(
            "<script>" +
                    "SELECT * FROM (" +
                    // 学生查询（核心改造点）
                    "  SELECT " +
                    "    u.user_id, " +
                    "    MAX(u.user_name) AS user_name, " +     //-- 聚合非分组字段
    "    MAX(u.nick_name) AS nick_name, " +    // -- 聚合非分组字段
    "    MAX(u.status) AS status, " +          // -- 聚合非分组字段
    "    MAX(cc.college_name) AS college_or_class_name, " + //-- 聚合非分组字段
    "    'student' AS user_type, " +
            "    GROUP_CONCAT(DISTINCT r.role_name ORDER BY r.role_sort SEPARATOR ', ') AS roles " +
            "  FROM sys_user u " +
            "  JOIN t_student_class sc ON u.user_id = sc.user_id " +
            "  JOIN t_college_class cc ON sc.college_class_id = cc.college_class_id " +
            "  JOIN sys_user_role ur ON u.user_id = ur.user_id " +
            "  JOIN sys_role r ON ur.role_id = r.role_id AND r.status = '0' AND r.del_flag = '0' " +
            "  WHERE cc.type = 'G' AND u.status = '0' " +
            "    <if test='userName != null and userName != \"\"'> AND u.user_name LIKE CONCAT('%', #{userName}, '%') </if> " +
            "    <if test='nickName != null and nickName != \"\"'> AND u.nick_name LIKE CONCAT('%', #{nickName}, '%') </if> " +
            "  GROUP BY u.user_id " +  //-- 只需按 user_id 分组
    "  UNION ALL " +
            // 教师查询（同理改造）
            "  SELECT " +
            "    u.user_id, " +
            "    MAX(u.user_name) AS user_name, " +
            "    MAX(u.nick_name) AS nick_name, " +
            "    MAX(u.status) AS status, " +
            "    MAX(cc.college_name) AS college_or_class_name, " +
            "    'teacher' AS user_type, " +
            "    GROUP_CONCAT(DISTINCT r.role_name ORDER BY r.role_sort SEPARATOR ', ') AS roles " +
            "  FROM sys_user u " +
            "  JOIN t_teacher_class tc ON u.user_id = tc.user_id " +
            "  JOIN t_college_class cc ON tc.college_class_id = cc.college_class_id " +
            "  JOIN sys_user_role ur ON u.user_id = ur.user_id " +
            "  JOIN sys_role r ON ur.role_id = r.role_id AND r.status = '0' AND r.del_flag = '0' " +
            "  WHERE cc.type = 'G' AND u.status = '0' " +
            "    <if test='userName != null and userName != \"\"'> AND u.user_name LIKE CONCAT('%', #{userName}, '%') </if> " +
            "    <if test='nickName != null and nickName != \"\"'> AND u.nick_name LIKE CONCAT('%', #{nickName}, '%') </if> " +
            "  GROUP BY u.user_id " +
            "  UNION ALL " +
            // 学院人员查询（同理改造）
            "  SELECT " +
            "    u.user_id, " +
            "    MAX(u.user_name) AS user_name, " +
            "    MAX(u.nick_name) AS nick_name, " +
            "    MAX(u.status) AS status, " +
            "    MAX(cc.college_name) AS college_or_class_name, " +
            "    'institute' AS user_type, " +
            "    GROUP_CONCAT(DISTINCT r.role_name ORDER BY r.role_sort SEPARATOR ', ') AS roles " +
            "  FROM sys_user u " +
            "  JOIN t_institute_class ic ON u.user_id = ic.user_id " +
            "  JOIN t_college_class cc ON ic.college_class_id = cc.college_class_id " +
            "  JOIN sys_user_role ur ON u.user_id = ur.user_id " +
            "  JOIN sys_role r ON ur.role_id = r.role_id AND r.status = '0' AND r.del_flag = '0' " +
            "  WHERE cc.type = 'C' AND u.status = '0' " +
            "    <if test='userName != null and userName != \"\"'> AND u.user_name LIKE CONCAT('%', #{userName}, '%') </if> " +
            "    <if test='nickName != null and nickName != \"\"'> AND u.nick_name LIKE CONCAT('%', #{nickName}, '%') </if> " +
            "  GROUP BY u.user_id " +
            ") AS combined_results " +
            "</script>"
    )
    List<TreeNodeUserVO> searchPaginationUsers(
            @Param("userName") String userName,
            @Param("nickName") String nickName
    );

    /*@Select(    "<script>" +
                "    SELECT \n" +
            "        u.user_id,\n" +
            "        MAX(u.user_name) AS user_name,\n" +
            "        MAX(u.nick_name) AS nick_name,\n" +
            "        MAX(u.status) AS status,\n" +
            "        MAX(cc.college_name) AS college_or_class_name,\n" +
            "        'institute' AS user_type,\n" +
            "        GROUP_CONCAT(DISTINCT r.role_name ORDER BY r.role_sort SEPARATOR ', ') AS roles\n" +
            "    FROM sys_user u\n" +
            "    JOIN t_institute_class ic ON u.user_id = ic.user_id\n" +
            "    JOIN t_college_class cc ON ic.college_class_id = cc.college_class_id\n" +
            "    JOIN sys_user_role ur ON u.user_id = ur.user_id\n" +
            "    JOIN sys_role r ON ur.role_id = r.role_id AND r.status = '0' AND r.del_flag = '0'\n" +
            "    WHERE \n" +
            "        cc.college_class_id = #{nodeId}  -- 关键过滤条件\n" +
            "        AND cc.type = 'C'\n" +
            "        AND u.status = '0'\n" +
            "        <if test='userName != null and userName != \"\"'> AND u.user_name LIKE CONCAT('%', #{userName}, '%') </if>\n" +
            "        <if test='nickName != null and nickName != \"\"'> AND u.nick_name LIKE CONCAT('%', #{nickName}, '%') </if>\n" +
            "    GROUP BY u.user_id\n" +
            "    ORDER BY roles ASC "+ //-- 按角色排序
                "</script>")*/
    List<TreeNodeUserVO> selectInstituteUsers(@Param("nodeId")Long nodeId,@Param("userName") String userName,@Param("nickName") String nickName);

 /*   @Select("<script>"+
            " SELECT * FROM (\n" +
            // -- 学生部分
            "        SELECT \n" +
            "            u.user_id,\n" +
            "            MAX(u.user_name) AS user_name,\n" +
            "            MAX(u.nick_name) AS nick_name,\n" +
            "            MAX(u.status) AS status,\n" +
            "            MAX(cc.college_name) AS college_or_class_name,\n" +
            "            'student' AS user_type,\n" +
            "            GROUP_CONCAT(DISTINCT r.role_name ORDER BY r.role_sort SEPARATOR ', ') AS roles\n" +
            "        FROM sys_user u\n" +
            "        JOIN t_student_class sc ON u.user_id = sc.user_id\n" +
            "        JOIN t_college_class cc ON sc.college_class_id = cc.college_class_id\n" +
            "        JOIN sys_user_role ur ON u.user_id = ur.user_id\n" +
            "        JOIN sys_role r ON ur.role_id = r.role_id AND r.status = '0' AND r.del_flag = '0'\n" +
            "        WHERE \n" +
            "            cc.college_class_id = #{nodeId}  -- 关键过滤条件\n" +
            "            AND cc.type = 'G'\n" +
            "            AND u.status = '0'\n" +
            "            <if test='userName != null and userName != \"\"'> AND u.user_name LIKE CONCAT('%', #{userName}, '%') </if>\n" +
            "            <if test='nickName != null and nickName != \"\"'> AND u.nick_name LIKE CONCAT('%', #{nickName}, '%') </if>\n" +
            "        GROUP BY u.user_id\n" +
            "        \n" +
            "        UNION ALL\n" +
            "        \n" +
            // -- 教师部分
            "        SELECT \n" +
            "            u.user_id,\n" +
            "            MAX(u.user_name) AS user_name,\n" +
            "            MAX(u.nick_name) AS nick_name,\n" +
            "            MAX(u.status) AS status,\n" +
            "            MAX(cc.college_name) AS college_or_class_name,\n" +
            "            'teacher' AS user_type,\n" +
            "            GROUP_CONCAT(DISTINCT r.role_name ORDER BY r.role_sort SEPARATOR ', ') AS roles\n" +
            "        FROM sys_user u\n" +
            "        JOIN t_teacher_class tc ON u.user_id = tc.user_id\n" +
            "        JOIN t_college_class cc ON tc.college_class_id = cc.college_class_id\n" +
            "        JOIN sys_user_role ur ON u.user_id = ur.user_id\n" +
            "        JOIN sys_role r ON ur.role_id = r.role_id AND r.status = '0' AND r.del_flag = '0'\n" +
            "        WHERE \n" +
            "            cc.college_class_id = #{nodeId}  " +
            "            AND cc.type = 'G'\n" +
            "            AND u.status = '0'\n" +
            "            <if test='userName != null and userName != \"\"'> AND u.user_name LIKE CONCAT('%', #{userName}, '%') </if>\n" +
            "            <if test='nickName != null and nickName != \"\"'> AND u.nick_name LIKE CONCAT('%', #{nickName}, '%') </if>\n" +
            "        GROUP BY u.user_id\n" +
            "    ) AS combined\n" +
            "    ORDER BY roles DESC, user_type "+ // -- 先按角色排序，再按用户类型排序
            "</script>")*/
    List<TreeNodeUserVO> selectTeacherAndStudents(@Param("nodeId") Long nodeId,@Param("userName") String userName,@Param("nickName") String nickName);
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
            ")\n" +
            "SELECT DISTINCT * FROM teacher_cte;")
    List<CollegeClass> getTeacherLinkNodeByUserId(@Param("userId")Long userId);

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
            ")\n" +
            "SELECT DISTINCT * FROM institute_cte;")
    List<CollegeClass> getInstituteLinkNodeByUserId(@Param("userId")Long userId);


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
     * 根据学院人员id和学生id集合查询，哪些学生属于学院的班级
     * @param Institute 学院人员的id
     * @param studentIds 需要查询的学生id集合
     * @return 已经绑定的学生id集合
     */
    @Select("<script> " +
            "    WITH RECURSIVE InstituteClasses AS (\n" +
            "        SELECT c.college_class_id, c.type\n" +
            "        FROM t_institute_class i\n" +
            "        INNER JOIN t_college_class c ON i.college_class_id = c.college_class_id\n" +
            "        WHERE i.user_id = #{Institute}\n" +
            "          AND c.type = 'C'\n" +
            "        UNION ALL\n" +
            "        SELECT cc.college_class_id, cc.type\n" +
            "        FROM t_college_class cc\n" +
            "        INNER JOIN InstituteClasses ic ON cc.parent_id = ic.college_class_id\n" +
            "    )\n" +
            "    SELECT DISTINCT sc.user_id\n" +
            "    FROM t_student_class sc\n" +
            "    INNER JOIN InstituteClasses ic ON sc.college_class_id = ic.college_class_id\n" +
            "    WHERE ic.type = 'G'\n" +
            "      AND sc.user_id IN\n" +
            "        <foreach collection='studentIds' item='id' open='(' separator=',' close=')'> \n" +
            "            #{id}\n" +
            "        </foreach>"+
            "</script>")
    List<Long> getStudentIdsByInstituteIdAndStudentIds(@Param("Institute") Long Institute, @Param("studentIds") Collection<Long> studentIds);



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
    @Select("SELECT * FROM t_college_class ")
    List<CollegeClass> getALLNode();

    /**
     * 查询班级有没有绑定老师
     * @param collegeClassId 班级id
     * @return 绑定了返回正数，否则返回0
     */
    @Select("SELECT COUNT(*)\n" +
            "FROM\n" +
            " t_teacher_class\n" +
            "WHERE\n" +
            "college_class_id = #{collegeClassId} ")
    int checkClassBingding(@Param("collegeClassId")Long collegeClassId);

    /**
     * 查询学生有没有绑定班级
     * @param studentId 学生id
     * @return 绑定了返回正数，否则返回0
     */
    @Select("SELECT COUNT(*)\n" +
            "FROM\n" +
            " t_student_class\n" +
            "WHERE\n" +
            "user_id = #{studentId}")
    int checkStudentBingding(@Param("studentId") Long studentId);

    @Select({
            "<script>",
            "SELECT u.user_id, u.user_name ",
            "FROM sys_user u ",
            "WHERE u.user_id IN ",
            "<foreach collection='userIds' item='id' open='(' separator=',' close=')'>",
            "   #{id}",
            "</foreach> ",
            "AND NOT EXISTS (",
            "   SELECT 1 FROM sys_user_role ur ",
            "   WHERE ur.user_id = u.user_id AND ur.role_id = #{roleId}",
            ")",
            "</script>"
    })
    List<SysUser> selectUsersWithoutRole(@Param("roleId") Long roleId,
                                         @Param("userIds") List<Long> userIds);

    /**
     * 根据父节点id和名称查询是否存在
     * @param parentId
     * @param name
     * @return
     */
    @Select("SELECT COUNT(*) FROM t_college_class WHERE parent_id = #{parentId} AND college_name = #{name}")
    boolean existsByParentIdAndName(@Param("parentId") Long parentId, @Param("name") String name);

    /**
     * 根据类型和名称查询是否存在
     * @param type
     * @param name
     * @return
     */
    @Select("SELECT COUNT(*) FROM t_college_class WHERE type = #{type} AND college_name = #{name}")
    boolean existsByTypeAndName(@Param("type") char type, @Param("name") String name);

    /**
     * 根据节点id查询学生数量(不能查询班级类型的节点)
     * @param nodeId 节点id
     * @return 学生数量
     */
    @Select("WITH RECURSIVE cte AS (\n" +
            "    SELECT college_class_id, parent_id, type\n" +
            "    FROM t_college_class\n" +
            "    WHERE parent_id = #{nodeId}\n" + // -- 替换为传入的节点ID
            "    UNION ALL\n" +
            "    SELECT c.college_class_id, c.parent_id, c.type\n" +
            "    FROM t_college_class c\n" +
            "    INNER JOIN cte ON c.parent_id = cte.college_class_id\n" +
            ")\n" +
            "SELECT COUNT(DISTINCT sc.user_id) AS total_students\n" +
            "FROM cte\n" +
            "JOIN t_student_class sc ON cte.college_class_id = sc.college_class_id\n" +
            "WHERE cte.type = 'G';\n" +
            "\n")
    Long getStudentCountByNodeId(@Param("nodeId") Long nodeId);

    /**
     * 根据年级集合绑定学生id集合
     * @param yearList 年级集合
     * @return 年级绑定班级学生的集合
     */
    @Select({
            "<script>",
            "SELECT",
            "  sc.user_id AS studentId,",
            "  sc.college_class_id AS classId,",
            "  M.college_class_id AS majorId",
            "FROM",
            "  t_student_class sc",
            "  INNER JOIN t_college_class G ON sc.college_class_id = G.college_class_id AND G.type = 'G'",
            "  INNER JOIN t_college_class M ON G.parent_id = M.college_class_id AND M.type = 'M'",
            "  INNER JOIN t_college_class Y ON M.parent_id = Y.college_class_id AND Y.type = 'Y'",
            "WHERE",
            "  Y.college_class_id IN",
            "  <foreach item='id' collection='yearList' open='(' separator=',' close=')'>",
            "    #{id}",
            "  </foreach>",
            "</script>"
    })
    List<CreateStudentsApllyInfo> findStudentsByYearList(@Param("yearList") List<CollegeClass> yearList);

    /**
     * 递归查询子节点
     *
     * 该方法使用SQL的WITH RECURSIVE语句来递归查询数据库中与给定ID相关的所有子节点，
     * 并根据指定的类型过滤结果该方法主要用于查询学院班级树结构中的特定类型子节点，
     * 例如查询某个班级下的所有子班级
     *
     * @param currentId 当前节点ID，用于确定递归查询的起点
     * @param targetType 目标类型，用于过滤最终查询结果
     * @return 返回符合条件的学院班级列表
     */
    @Select({
            "WITH RECURSIVE sub_tree AS (",
            "   SELECT college_class_id, parent_id, type, college_name",
            "   FROM t_college_class",
            "   WHERE college_class_id = #{currentId}",
            "   UNION ALL",
            "   SELECT c.college_class_id, c.parent_id, c.type, c.college_name",
            "   FROM t_college_class c",
            "   INNER JOIN sub_tree st ON c.parent_id = st.college_class_id",
            ")",
            "SELECT * FROM sub_tree",
            "WHERE type = #{targetType}"
    })
    List<CollegeClass> selectSubNodes(@Param("currentId") Long currentId, @Param("targetType") String targetType);
}

