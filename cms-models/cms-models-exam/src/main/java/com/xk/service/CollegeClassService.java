package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cms.common.core.exception.ServiceException;
import com.cms.common.core.web.domain.Response;
import com.xk.domain.dto.BatchDeleteStudentTeacherDto;
import com.xk.domain.dto.CollegeClassDto;
import com.xk.domain.dto.CreateClassDto;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.vo.CollegeClassDetailVo;
import com.xk.domain.vo.CollegeClassVo;
import com.xk.domain.vo.TreeNodeUserVO;
import com.xk.entity.AnnuHeadCount;
import com.xk.entity.CollegeClass;
import com.xk.enums.NodeType;
import com.xk.enums.SysRoleEnum;
import com.xk.pojo.TreeNode;
import com.xk.pojo.dto.MajorRanDto;
import com.xk.pojo.dto.NodeCreateRequest;
import com.xk.pojo.dto.NodeUpdateRequest;
import com.xk.pojo.dto.UpdateNodeYearlyNumber;
import com.xk.pojo.vo.MajorRankVo;
import com.xk.pojo.vo.YearlyNumberVo;
import com.xk.entity.AnnuPrizeApplyRank;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.util.List;



/**
 * 班级表(CollegeClass)表服务接口
 *
 * @author YaWu
 * @since 2024-12-14 23:59:51
 */
public interface CollegeClassService extends IService<CollegeClass> {
    /**
     * 根据节点id获取,当前节点的顶级节点
     * @param nodeId 节点id
     * @return
     */
    CollegeClass getTopLevelCollege(Long nodeId);

    /**
     * 传入班级id集合(其他的实际也可以),校验是不是同一个学院
     * @param classIds
     */
    void validateSameCollege(List<Long> classIds);
    /**
     * 根据节点id和年度id获取,当前节点设置年度人数
     * @param nodeId 节点id
     * @param yearlyId 年度id
     * @return
     */
    AnnuHeadCount selecyYearlyNumberByNodeIdAndYearlyId(Long nodeId, Long yearlyId);

    /**
     * 判断传入节点是否属于当前用户
     * @param nodeId
     * @return true(是)/false(否)
     */
    boolean isNodeBelongsToUser(Long nodeId);

    /**
     * 判断传入节点是不是属于当前用户,老师专业
     * @ param nodeId 节点id
     * @return true(是)/false(否)
     */
    boolean isNodeBelongsToTeacher(Long nodeId);
    /**
     * 判断传入节点是不是属于当前用户,学院人员判断专用
     * @param nodeId 节点id
     * @return true(是)/false(否)
     */
    boolean isNodeBelongsToCollegeUser(Long nodeId);
    /**
     * 传入节点id获取当前节点下面绑定学生总人
     * @param nodeId 节点id
     * @param nodeType 节点类型
     * @return 学生总人
     */
    Long getStudentCountByNodeId(Long nodeId, NodeType nodeType);

    /**
     * 全角色(学生除外)获取树结构节点
     * @return
     */
    List<TreeNode> getTreeNode();

    /**
     *全角色(学生除外)获取树结构节点 (不包含班级节点)
     * @return
     */
    List<TreeNode> getAwardsNumberNode(Long annuPrizeId);

    /**
     * 获取当前用户节点(包括父节点,和自己在子节点 )
     * @return 拥有的节点和所有对应父节点(老师和学院都可以使用这个方法,已经去重,并且构建好结构)
     */
    List<TreeNode> getOwnAllNode();

    /**
     * 获取全部节点(是管理员才可以调用这个方法,但是没有代码限制)
     * @return 全部节点的集合,没有构建树结构
     */
    List<CollegeClass>  getALLNode();

    /**
     * 删除节点,判断是否存在子节点,存在可以删除<br>
     * 并且不能绑定人员
     * 删除失败会抛出异常
     * @param nodeId 要删除节点id
     */
     int deleteNode(Long nodeId);


    /**
     * 传入学生id集合判断,是否属于当前老师的学生<br/>
     * 传入的学生id不存在就会抛出异常<br/>
     * 还有不是老师绑定的学生也会抛出异常
     * @param studentUserName 学生学号
     */
    void checkStudentTeacherRole(List<String> studentUserName);

    /**
     * 判断传入的学生id集合是不是,当前学院人员的学生<br/>
     * 传入的学生id不存在就会抛出异常<br/>
     * 还有不是学院绑定的学生也会抛出异常
     * @param studentUserName 学生学号
     */
    void checkStudentBingding(List<String> studentUserName);


    /**
     * 传入学生学号集合判断,是否属于当前用户老师和学院人员的角色同时校验
     * @param studentIds 学生学号
     */
    void checkStudentsUser(List<String> studentIds);

    /**
     * 当前用户(老师) 获取自己绑定班级
     * @return 如果没有绑定班级就返回空集合
     */
    List<Long> teacherGetClassIds();

    /**
     * 传入班级id判断有没有绑定老师
     * @param collegeClassId 班级id
     * @return 绑定老师返回true,没有绑定老师返回false
     */
    boolean checkClassBingding(Long collegeClassId);

    /**
     * 传入学生id判断有没有绑定班级
     * @param studentId 学生id
     * @return 绑定班级返回true,没有绑定班级返回false
     */
    boolean checkStudentBingding(Long studentId);


    /**
     * 从结构树关系查询用户信息
     * @param userName 账号
     * @param nickName 姓名
     * @return 用户信息集合
     */
    List<TreeNodeUserVO> selectUser(String userName, String nickName);


    /**
     * 创建节点
     * @param request 节点信息
     * @return 创建成功返回true,创建失败返回false
     */
    boolean createNode( NodeCreateRequest request);

    /**
     * 学院结果人员绑定
     * @param file 文件
     * @param type 学院(college)/老师(teacher)/学生(student)
     * @return
     */
    boolean batchBinding( MultipartFile file,   String type);
    /**
     *
     * 根据节点id进行查询用户
     * @param nodeId 节点id
     * @param nodeType 节点类型,只能C和G类型
     * @param userName 账号搜索
     * @param nickName 名字搜索
     * @return 用户列表
     */
    List<TreeNodeUserVO> listUsersByNode(Long nodeId, NodeType nodeType, String userName, String nickName);

    /**
     * 创建班级
     * @param createClassDto
     * @return
     */
    Response createClass(CreateClassDto createClassDto);
    /**
     * 查询班级列表
     */
    PageDTO<CollegeClassVo> exportClass(CollegeClassDto collegeClassDto);

    /**
     * 班级批量导入学生和老师
     * @param file
     */
    String importTeacherStudent(MultipartFile file);

    /**
     * 批量删除学生老师关系
     * @param batchDeleteStudentTeacherDto
     */
    void batchDeleteTeacherStudent(BatchDeleteStudentTeacherDto batchDeleteStudentTeacherDto);

    /**
     * 根据班级id返回老师的和学生列表
     *
     * @param collegeClassId
     * @param teacherUserName
     * @param teacherNickName
     * @param teacherPageNum
     * @param teacherPageSize
     * @param studentUserName
     * @param studentNickName
     * @param studentPageNum
     * @param studentPageSize
     * @return
     */
    CollegeClassDetailVo queryClassTeacherStudents(Long collegeClassId, String teacherUserName, String teacherNickName,
                                                   Integer teacherPageNum, Integer teacherPageSize, String studentUserName,
                                                   String studentNickName, Integer studentPageNum, Integer studentPageSize);

    /**
     * 获取批量导入组织模板
     * @param response
     * @return
     */
    boolean getBatchBinding(HttpServletResponse response);

    /**
     * 判断当前用户是否有角色
     * @param sysRoleEnums
     * @return
     */
    boolean hasRole(SysRoleEnum... sysRoleEnums) ;
    /**
     * 更新节点
     * @param request
     * @return true:更新成功,false:更新失败
     */
    boolean updateNode( NodeUpdateRequest request);

    /**
     * 获取申请报,复杂条件查询
     * @param dto
     * @return
     */
    PageDTO<AnnuPrizeApplyRank> getMajorRanking(MajorRanDto dto);
    /**
     * 根据当前节点ID和目标节点类型，查找当前节点下的子节点
     *
     * @param currentId 当前节点ID，用于查找当前节点
     * @param targetType 目标节点类型，表示要查找的子节点的类型
     * @return 返回符合目标节点类型的子节点列表
     * @throws ServiceException 如果当前节点不存在或目标节点类型不合法，则抛出服务异常
     */
     List<CollegeClass> findChildren(Long currentId, NodeType targetType);

    /**
     * 根据节点id进行查询用户
     * @param nodeId 节点id
     * @param nodeType 节点类型,只能C和G类型
     * @param userName 账号搜索
     * @param nickName 名字搜索
     */
    void checkListUsersByNode(Long nodeId, NodeType nodeType, String userName, String nickName);

    /**
     * 修改节点年度人数<br>
     * 只能学院和管理员可以进行
     * @param request
     * @return
     */
    boolean updateNodeYearlyNumber( UpdateNodeYearlyNumber request);

    /**
     * 根据年度id和节点id导出评奖汇总信息
     * @param response
     * @param dto
     * @return
     */
    void exportPrizeRanking(HttpServletResponse response, MajorRanDto dto);

    /**
     * 根据用户id和学院id解除学院管理员的绑定关系
     * @param userId 用户id
     * @param collegeClassId 学院id
     * @return
     */
    boolean deleteInstitute(Long userId, Long collegeClassId);
}

