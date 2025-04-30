package com.xk.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.lang.Assert;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONUtil;
import com.alibaba.excel.util.StringUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cms.common.core.enums.UserStatus;
import com.cms.common.core.exception.ServiceException;
import com.cms.common.core.utils.ExcelUtils;
import com.cms.common.core.web.domain.Response;
import com.cms.common.security.utils.SecurityUtils;
import com.cms.system.api.domain.pojo.SysRole;
import com.cms.system.api.domain.pojo.SysUser;
import com.cms.system.api.domain.pojo.SysUserRole;
import com.xk.constant.ClassConstant;
import com.xk.constant.DictTypeConstant;
import com.xk.domain.dto.*;
import com.xk.domain.vo.CollegeClassDetailVo;
import com.xk.domain.vo.CollegeClassVo;
import com.xk.domain.vo.SysUserVo;
import com.xk.domain.vo.TreeNodeUserVO;
import com.xk.entity.*;
import com.xk.enums.NodeType;
import com.xk.enums.SysRoleEnum;
import com.xk.mapper.*;
import com.xk.pojo.TreeNode;
import com.xk.pojo.dto.MajorRanDto;
import com.xk.pojo.dto.NodeCreateRequest;
import com.xk.pojo.dto.NodeUpdateRequest;
import com.xk.pojo.dto.UpdateNodeYearlyNumber;
import com.xk.pojo.vo.MajorRankVo;
import com.xk.pojo.vo.ScoresVo;
import com.xk.pojo.vo.YearlyNumberVo;
import com.xk.service.*;
import com.xk.utils.BeanCopyUtils;
import com.xk.utils.ExcelExportUtils;
import com.xk.utils.MyTreeUtil;
import com.xk.entity.AnnuPrizeApplyRank;
import com.xk.service.AnnuPrizeApplyRankService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 班级表(CollegeClass)表服务实现类
 *
 * @author YaWu
 * @since 2024-12-14 23:59:51
 */
@Service("collegeClassService")
@RequiredArgsConstructor
public class CollegeClassServiceImpl extends ServiceImpl<CollegeClassMapper, CollegeClass> implements CollegeClassService {
    /**
     * 学校结构的mapp
     */
    private final CollegeClassMapper baseMapper;
    /**
     * 学生绑定班级表
     */
    private final StudentClassMapper studentClassMapper;
    /**
     * 教师绑定班级表
     */
    private final TeacherClassMapper teacherClassMapper;
    /**
     * 学院关联结构表
     */
    private final InstituteClassMapper instituteClassMapper;
    /**
     * 角色服务
     */
    private final SysRoleService sysRoleService;

    /**
     * 用户角色对照服务
     */
    private final SysUserRoleService sysUserRoleService;

    /**
     * 用户表
     */
    private final SysUserService sysUserService;

    /**
     * 字典数据表
     */
    private final DictDataService dictDataService;

    /**
     * 学生班级对照表
     */
    private final StudentClassService studentClassService;

    /**
     * 老师班级对照表
     */
    private final TeacherClassService teacherClassService;
    /**
     * 学院班级对照表
     */
    private final InstituteClassService instituteClassService;
    /**
     * 年度人数
     */
    private final AnnuHeadCountService annuHeadCountService;
    /**
     * 年度表
     */
    private final AnnuPrizeService annuPrizeService;
    /**
     * 奖学金申请表
     */
    private final AnnuPrizeApplyService annuPrizeApplyService;
    /**
     * 成绩表
     */
    private final ScoresMapper scoresMapper;
    /**
     * 年度报名人数表
     */
    private final AnnuHeadCountMapper annuHeadCountMapper;
    /**
     * 申请表的视图有成就排名
     */
    private final AnnuPrizeApplyRankService annuPrizeApplyRankService;

    @Override
    public CollegeClass getTopLevelCollege(Long nodeId) {
        CollegeClass node = this.getById(nodeId);
        if(node == null){
            throw new ServiceException("当前节点不存在");
        } else if (NodeType.COLLEGE == NodeType.fromCode(node.getType())) {
            return node;
        }
        return baseMapper.getTopLevelCollege(nodeId);
    }

    /**
     * 判断传入的班级节点 ID 是否属于同一个学院
     *
     * @param classIds 班级 ID 集合
     */
    @Override
    public void validateSameCollege(List<Long> classIds) {
        if (CollUtil.isEmpty(classIds)) {
            throw new ServiceException("班级 ID 集合不能为空");
        }

        // 查询班级节点的学院 ID
        Set<String> collegeNames = classIds.stream()
                .map(this::findCollegeNameByClassId)
                .collect(Collectors.toSet());

        // 判断是否所有班级都属于同一个学院
        if (collegeNames.size() > 1) {
            throw new ServiceException("班级 ID " + classIds + " 不属于同一个学院: " + collegeNames);
        }
    }

    /**
     * 递归查找班级节点所属的学院名称
     *
     * @param classId 班级 ID
     * @return 学院名称
     */
    private String findCollegeNameByClassId(Long classId) {
        CollegeClass node = baseMapper.selectById(classId);
        CollegeClass nodeTmpe = node;
        if (node == null) {
            throw new ServiceException("班级 ID " + classId + " 不存在");
        }

        // 递归向上查找，直到找到学院节点
        while (node != null
                && !(NodeType.COLLEGE == NodeType.fromCode(node.getType()))) {
            node = baseMapper.selectById(node.getParentId());
        }

        if (node == null) {
            throw new ServiceException("班级:" + nodeTmpe.getCollegeName() + ",无法找到对应的学院");
        }
        return node.getCollegeName();
    }


    @Transactional
    @Override
    public int deleteNode(Long nodeId) {
        // 1. 检查节点是否存在
        CollegeClass node = this.getById(nodeId);
        if (node == null) {
            throw new ServiceException("节点不存在");
        }

        // 2. 检查是否存在子节点
        if (baseMapper.countChildrenByParentId(nodeId) > 0) {
            throw new ServiceException("存在子节点，无法删除");
        }


        // 3. 检查人员绑定
        NodeType type = NodeType.fromCode(node.getType());
        boolean hasBindings = false;
        switch (type) {
            case CLASS: // G类型：检查学生和教师
                int studentCount = studentClassMapper.countByClassId(nodeId);
                int teacherCount = teacherClassMapper.countByClassId(nodeId);
                hasBindings = (studentCount + teacherCount) > 0;
                break;
            case COLLEGE: // C类型：检查学院人员
                int instituteCount = instituteClassMapper.countByCollegeId(nodeId);
                hasBindings = instituteCount > 0;
                break;
            default: // 其他类型无需检查
                break;
        }
        if (hasBindings) {
            throw new ServiceException("存在人员绑定，无法删除");
        }

        // 3. 执行删除
        int i = baseMapper.deleteById(nodeId);
        if (i == 0) {
            throw new ServiceException("删除失败");
        }
        return i;
    }

    @Override
    public void checkStudentTeacherRole(List<String> studentUserName) {
        //参数校验
        if (CollUtil.isEmpty(studentUserName)) {
            throw new ServiceException("参数不能为空");
        }
        List<String> erroeMessages = new ArrayList<>();
        Long userId = SecurityUtils.getUserId();//当前用户id
        //1.校验学生学号是否存在

        List<SysUser> studentUser = sysUserService.lambdaQuery().in(SysUser::getUserName,studentUserName).list();
       //1.1查出的学生转换 set集合存储学号
        List<String> userNameSet = studentUser.stream().map(SysUser::getUserName).collect(Collectors.toList());
        //1.2判断传入学号是否在学生表中存在
        studentUserName.forEach(userName -> {
            if (!userNameSet.contains(userName)) {
                erroeMessages.add("学号:"+userName+"");
            }
        });

        if (CollUtil.isNotEmpty(erroeMessages)) {
            throw new ServiceException("以下学号不存在数据库当中:"+StrUtil.join("\n", erroeMessages));
        }
        //2.学生是否为老师的学生
        //2.1学生实体类转到id集合
        Set<Long> idSet = studentUser.stream().map(SysUser::getUserId).collect(Collectors.toSet());
        //2.2 根据老师id和学生id集合查询，哪些学生属于老师的班级
        List<Long> myStudentIdList = baseMapper.getStudentIdsByTeacherIdAndStudentIds(userId, idSet);
        Set<Long> set = myStudentIdList.stream().collect(Collectors.toSet());//转换set
        studentUser.forEach(user -> {//遍历传入用户集合,进行判断是否和老师存在绑定关系,不存在记录抛出异常
            if (!set.contains(user.getUserId())) {
                erroeMessages.add(user.getNickName());
            }
        });
        if (CollUtil.isNotEmpty(erroeMessages)) {
            throw new ServiceException("这些不是你的学生,不能进行操作:"+StrUtil.join("\n", erroeMessages));
        }
    }

    @Override
    public void checkStudentBingding(List<String> studentUserName) {
        //参数校验
        if (CollUtil.isEmpty(studentUserName)) {
            throw new ServiceException("参数不能为空");
        }
        List<String> erroeMessages = new ArrayList<>();
        Long userId = SecurityUtils.getUserId();//当前用户id
        //1.校验学生学号是否存在

        List<SysUser> studentUser = sysUserService.lambdaQuery().in(SysUser::getUserName,studentUserName).list();
        //1.1查出的学生转换 set集合存储学号
        List<String> userNameSet = studentUser.stream().map(SysUser::getUserName).collect(Collectors.toList());
        //1.2判断传入学号是否在学生表中存在
        studentUserName.forEach(userName -> {
            if (!userNameSet.contains(userName)) {
                erroeMessages.add("学号:"+userName+"");
            }
        });

        if (CollUtil.isNotEmpty(erroeMessages)) {
            throw new ServiceException("以下学号不存在数据库当中:"+StrUtil.join("\n", erroeMessages));
        }

        //2.学生是否为学院人员下面的学生

        //2.1查出来学生集合转id
        Set<Long> idSet = studentUser.stream().map(SysUser::getUserId).collect(Collectors.toSet());
        //2.2 查询当前用户学院和学生  已经绑定的学生id集合
        List<Long> myStudentIdList = baseMapper.getStudentIdsByInstituteIdAndStudentIds(userId, idSet);
        Set<Long> set = myStudentIdList.stream().collect(Collectors.toSet());//转换set
        //2.3遍历参数不在绑定集合当中
        studentUser.forEach(user -> {//遍历传入用户集合,进行判断是否是学院下面的学生,不存在记录抛出异常
            if (!set.contains(user.getUserId())) {
                erroeMessages.add(user.getNickName());
            }
        });
        if (CollUtil.isNotEmpty(erroeMessages)) {
            throw new ServiceException("这些不是你的学生,不能进行操作:"+StrUtil.join("\n", erroeMessages));
        }
    }

    @Override
    public void checkStudentsUser(List<String> studnetCode) {
        //参数校验
        if (CollUtil.isEmpty(studnetCode)) {
            throw new ServiceException("参数不能为空");
        }
        List<String> erroeMessages = new ArrayList<>();
        Long userId = SecurityUtils.getUserId();//当前用户id
        //1.校验学生学号是否存在
        HashSet<String> userNameSet = new HashSet<>(studnetCode);//去重

        List<SysUser> studentUser = sysUserService.list(new LambdaQueryWrapper<SysUser>().in(SysUser::getUserName, userNameSet));

        Map<String, SysUser> userMap = studentUser.stream().collect(Collectors.toMap(SysUser::getUserName, e -> e));

        userNameSet.forEach(userName -> {
            if(!userMap.containsKey(userName)){
                erroeMessages.add("学生学号为" + userName + "的用户不存在");
            }
        });

        if (CollUtil.isNotEmpty(erroeMessages)) {
            throw new ServiceException(StrUtil.join("\n", erroeMessages));
        }

        //查询学生集合转为id集合
        List<Long> idList = studentUser.stream().map(e -> e.getUserId()).collect(Collectors.toList());

        //当前操作用户为管理员
        if (hasRole(SysRoleEnum.ADMIN, SysRoleEnum.QU_ADMIN)) {
            return;
        }

        //2.学生是否为学院人员下面的学生
        List<Long> collegeStudentIdList = baseMapper.getStudentIdsByInstituteIdAndStudentIds(userId, idList);
        //3.学生是否为老师的学生
        List<Long> teacherStudentIdList = baseMapper.getStudentIdsByTeacherIdAndStudentIds(userId, idList);

        //4.查询出来已经绑定集合进行合并为一个集合
        Collection<Long> myStudentIdList = CollUtil.addAll(collegeStudentIdList, teacherStudentIdList);

        //5.遍历传入用户集合,进行判断是不是当前用户下面的学院
        Set<Long> set = myStudentIdList.stream().collect(Collectors.toSet());//转换set
        studentUser.forEach(user -> {//遍历传入用户集合,进行判断是否是学院下面的学生,不存在记录抛出异常
            if (!set.contains(user.getUserId())) {
                erroeMessages.add(user.getNickName());
            }
        });
        if (CollUtil.isNotEmpty(erroeMessages)) {
            throw new ServiceException("这些不是你的学生,不能进行操作:"+StrUtil.join("\n", erroeMessages));
        }
    }

    @Override
    public List<Long> teacherGetClassIds() {
        List<TeacherClass> list = teacherClassService.list(new LambdaQueryWrapper<TeacherClass>().eq(TeacherClass::getUserId, SecurityUtils.getUserId()));
        return list==null?
                Collections.emptyList():
                list.stream()
                        .map(TeacherClass::getCollegeClassId)
                        .collect(Collectors.toList());
    }

    @Override
    public boolean checkClassBingding(Long collegeClassId) {
        if(collegeClassId == null){
            throw new ServiceException("参数不能为空");
        }
        int i= baseMapper.checkClassBingding( collegeClassId);
        return i > 0;
    }

    @Override
    public boolean checkStudentBingding(Long studentId) {
        if(studentId == null){
            throw new ServiceException("参数不能为空");
        }
        int i= baseMapper.checkStudentBingding( studentId);
        return i>0;
    }

    @Override
    public List<TreeNodeUserVO> selectUser(String userName, String nickName) {
        List<TreeNodeUserVO> userVOS = baseMapper.searchPaginationUsers(userName, nickName);
        return CollUtil.isEmpty(userVOS)? Collections.emptyList():userVOS;
    }

    @Override
    @Transactional
    public boolean createNode(NodeCreateRequest request) {
        // 校验节点类型有效性
        NodeType nodeType = validateAndGetNodeType(request.getType());

        // 校验父节点逻辑
        validateParentNode(request, nodeType);

        // 校验节点名称唯一性
        validateNodeNameUniqueness(request, nodeType);

        // 校验年级类型命名,只能 xxxx级进行命名
        if (nodeType == NodeType.GRADE) {
            validateGradeType(request);
        }


        // 构建节点实体
        CollegeClass node = buildNodeEntity(request, nodeType);

        try {
            // 插入数据库
            return baseMapper.insert(node) > 0;
        } catch (DuplicateKeyException e) {
            throw new ServiceException("节点名称已存在");
        } catch (DataIntegrityViolationException e) {
            throw new ServiceException("数据不合法，请检查父节点是否存在");
        }
    }
    // 定义正则表达式
    private static final String LEVEL_REGEX = "^\\d{4}级$";

    /**
     * 年级类型命名校验
     * @param request
     */
    private void validateGradeType(NodeCreateRequest request) {
        if(!Pattern.matches(LEVEL_REGEX, request.getCollegeName())){
            throw new ServiceException("年级命名格式不正确,请使用xxxx级进行命名");
        }
    }

    /**
     * 校验节点类型有效性
     * @param type 节点类型
     * @return
     */
    private NodeType validateAndGetNodeType(String type) {
        if (type == null || type.length() != 1) {
            throw new ServiceException("无效的节点类型");
        }
        try {
            return NodeType.fromCode(type.charAt(0));
        } catch (Exception e) {
            throw new ServiceException("无效的节点类型");
        }
    }

    /**
     * 校验父节点逻辑
     * @param request
     * @param nodeType
     */
    private void validateParentNode(NodeCreateRequest request, NodeType nodeType) {
        if (nodeType == NodeType.COLLEGE) {// 如果是学院节点，则不能有父节点
            if (request.getParentId() != null) {
                throw new ServiceException("学院节点不能有父节点");
            }
        } else { // 如果是其他节点，则必须有父节点
            if (request.getParentId() == null) {
                throw new ServiceException("父节点ID不能为空");
            }

            CollegeClass parent = baseMapper.selectById(request.getParentId());
            if (parent == null) {
                throw new ServiceException("父节点不存在");
            }

            // JDK8兼容写法
            NodeType expectedParentType;
            switch (nodeType) {
                case GRADE:
                    expectedParentType = NodeType.COLLEGE;
                    break;
                case MAJOR:
                    expectedParentType = NodeType.GRADE;
                    break;
                case CLASS:
                    expectedParentType = NodeType.MAJOR;
                    break;
                default:
                    throw new ServiceException("无效的节点类型");
            }
            //校验父节点类型是否正确
            if (NodeType.fromCode(parent.getType().charAt(0)) != expectedParentType) {
                throw new ServiceException("父节点类型应为" + expectedParentType.getDescription());
            }
        }
    }

    /**
     * 校验节点名称唯一性
     * @param request 请求
     * @param nodeType 创建节点类型
     */
    private void validateNodeNameUniqueness(NodeCreateRequest request, NodeType nodeType) {
        Long parentId = (nodeType == NodeType.COLLEGE ? null : request.getParentId());

        // 校验同一父节点下名称唯一
        if (baseMapper.existsByParentIdAndName(parentId, request.getCollegeName())) {
            throw new ServiceException("同一父节点下名称已存在");
        }

        // 校验班级名称全局唯一
        if (nodeType == NodeType.CLASS && baseMapper.existsByTypeAndName(NodeType.CLASS.getCode(), request.getCollegeName())) {
            throw new ServiceException("班级名称已存在");
        }
    }

    /**
     *  构建节点实体
     * @param request 请求
     * @param nodeType 创建节点类型
     * @return
     */
    private CollegeClass buildNodeEntity(NodeCreateRequest request, NodeType nodeType) {
        CollegeClass node = new CollegeClass();
        node.setParentId(nodeType == NodeType.COLLEGE ? null : request.getParentId());
        node.setType(String.valueOf(nodeType.getCode()));
        node.setCollegeName(request.getCollegeName());
        node.setCreateTime(new Date());
        node.setUpdateTime(new Date());
        // 设置创建人信息（需要根据实际业务补充）
        return node;
    }


    @Override
    @Transactional
    public boolean batchBinding(MultipartFile file, String type) {
        //读取文件不能为空
        List<StructurePersonnelImportDTO> list = dataRead(file);
        //绑定绑定节点校验是否存在
        checkNodeExist(list,"college".equals(type)?NodeType.COLLEGE:NodeType.CLASS);
        //校验用户都存在
        checkUserName(list,"college".equals(type)?
                SysRoleEnum.COLLEGE_ADMIN:
                ("teacher".equals(type)?SysRoleEnum.TEACHER:SysRoleEnum.STUDENT));
        //todo 这些用户都有指定角色
        //checkUserRole(list,type);
        //根据导入类型进行校验
        boolean isLandscape = false;
        if("college".equals(type)){
            isLandscape = bindCollege(list);
        }else if("teacher".equals(type)){ //一个班级只能绑定一个老师
            isLandscape = bindTeacher(list);
        }else if("student".equals(type)){ //一个学生只能绑定一个班级
            isLandscape = bindStudent(list);
        }else{
            throw new ServiceException("导入类型错误");
        }
        return isLandscape;
    }

    /**
     * 学生绑定一个学生只能绑定一个班级
     * @param list
     * @return
     */
    private boolean bindStudent(List<StructurePersonnelImportDTO> list) {
        //查询用户账号
        List<SysUser> userList = sysUserService.lambdaQuery()
                .in(SysUser::getUserName,
                        list.stream().map(e -> e.getUserCode()).collect(Collectors.toList()))
                .list();
        //查询哪些用户意见绑定过
        Set<Long> userIds = studentClassService.lambdaQuery()
                .in(StudentClass::getUserId,
                        userList.stream().map(e -> e.getUserId()).collect(Collectors.toList()))
                .list().stream().map(e -> e.getUserId()).collect(Collectors.toSet());

        //把用户账号转成map key:用户id value:用户账号
        Map<Long, SysUser> keyIdList = userList.stream().collect(Collectors.toMap(SysUser::getUserId, e->e));

        //把已经绑定过用户转换实体类
        List<SysUser> repeatUserList = userIds.stream().map(id -> {
            return keyIdList.get(id);
        }).collect(Collectors.toList());


        //把绑定过的用户账号转成map key:用户账号 value:用户实体类
        Map<String, SysUser> userBindingMap = repeatUserList.stream().collect(Collectors.toMap(SysUser::getUserName, e -> e));

        // 错误信息记录
        List<String> erroeMessages = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            StructurePersonnelImportDTO dto = list.get(i);
            if (userBindingMap.containsKey(dto.getUserCode())) {
                erroeMessages.add("第" + (i + 2) + "行,账号:" + dto.getUserCode()+" 姓名:"+dto.getNickName());
            }
        }
        if (CollUtil.isNotEmpty(erroeMessages)) {
            throw new ServiceException("这些用户已经绑定过班级,不能进行操作:"+StrUtil.join("\n", erroeMessages));
        }

        //写入数据库

        Map<String, SysUser> dataMap = userList.stream().collect(Collectors.toMap(SysUser::getUserName, e -> e));

        Map<String, CollegeClass> map = lambdaQuery().in(CollegeClass::getCollegeName, list.stream().map(e -> e.getCollegeName()).collect(Collectors.toList()))
                .list().stream().collect(Collectors.toMap(CollegeClass::getCollegeName, e -> e));

        List<StudentClass> newData = new ArrayList<>();
        list.forEach(e->{
            StudentClass studentClass = new StudentClass();
            studentClass.setUserId(dataMap.get(e.getUserCode()).getUserId());
            studentClass.setCollegeClassId(map.get(e.getCollegeName()).getCollegeClassId());
            newData.add(studentClass);
        });
        return  studentClassService.saveBatch(newData);

    }

    /**
     * 老师绑定,一个班级只能绑定一个老师
     * @param list
     * @return
     */
    private boolean bindTeacher(List<StructurePersonnelImportDTO> list) {
        //节点名字
        List<String> nodeName = list.stream().map(e -> e.getCollegeName()).collect(Collectors.toList());
        //节点实体类
        List<CollegeClass> nodeList = lambdaQuery().in(CollegeClass::getCollegeName, nodeName).eq(CollegeClass::getType, NodeType.CLASS.getCode())
                .list();
        //转换map key:节点id value:节点名称
        Map<Long, String> nodeMap = nodeList.stream()
                .collect(Collectors.toMap(e -> e.getCollegeClassId(), e -> e.getCollegeName()));
        //查询已经绑定老师的节点
        List<Long> bindingNodeIds = teacherClassService.lambdaQuery()
                .in(TeacherClass::getCollegeClassId,
                        nodeList.stream().map(e -> e.getCollegeClassId()).collect(Collectors.toList()))
                .list().stream().map(e -> e.getCollegeClassId()).collect(Collectors.toList());
        //错误信息
        List<String> erroeMessages = new ArrayList<>();
        bindingNodeIds.forEach(nodeId->{
            if(nodeMap.containsKey(nodeId)){
                erroeMessages.add(nodeMap.get(nodeId));
            }
        });
        if (CollUtil.isNotEmpty(erroeMessages)) {
            throw new ServiceException("这些班级已经绑定老师,不能进行操作:"+StrUtil.join("\n", erroeMessages));
        }

        //2.写入数据库
        //查询用户id map集合 key:用户名 value:用户id
        Map<String, Long> userNameMap = sysUserService.lambdaQuery()
                .in(SysUser::getUserName, list.stream().map(StructurePersonnelImportDTO::getUserCode).collect(Collectors.toList()))
                .list().stream()
                .collect(Collectors.toMap(SysUser::getUserName, SysUser::getUserId));

        // 节点key:节点名称 value:节点id
        Map<String, Long> nodeKeyNameMap = nodeList.stream().collect(Collectors.toMap(CollegeClass::getCollegeName, e -> e.getCollegeClassId()));
        List<TeacherClass> newDateList =  new ArrayList<>();

        //遍历导入数据,封装数据写入数据库
        list.forEach(e->{
            TeacherClass newData = new TeacherClass();
            newData.setUserId(userNameMap.get(e.getUserCode()));
            newData.setCollegeClassId(nodeKeyNameMap.get(e.getCollegeName()));
            newDateList.add(newData);
        });

        if (CollUtil.isEmpty(newDateList)) {
            throw new ServiceException("没有需要导入的数据");
        }

        return  teacherClassService.saveBatch(newDateList);

    }

    /**
     * 学院人员绑定
     * @param list
     * @return
     */
    private boolean bindCollege(List<StructurePersonnelImportDTO> list) {
        //1.查询已经绑定过的
        List<InstituteClass> instituteClassList = instituteClassService.lambdaQuery()
                .in(InstituteClass::getUserId, list.stream().map(StructurePersonnelImportDTO::getUserCode).collect(Collectors.toList()))
                .list();
        //2查询要绑定学院的id
        List<CollegeClass> classList = lambdaQuery()
                .in(CollegeClass::getCollegeName, list.stream().map(StructurePersonnelImportDTO::getCollegeName).collect(Collectors.toList()))
                .list();
        Set<Long> set = classList
                .stream()
                .map(e -> e.getCollegeClassId())
                .collect(Collectors.toSet());
        //3.匹配出来有重复绑定
        List<InstituteClass> repeatUserList = instituteClassList.stream()
                .filter(e -> e.getCollegeClassId() != null && set.contains(e.getCollegeClassId()))
                .collect(Collectors.toList());

        //4.记录重新绑定用户信息
        List<String> erroeMessages = new ArrayList<>();
        //绑定节点 key为节点id value为节点实体类
        Map<Long, CollegeClass> classKeyIdMap = classList.stream().collect(Collectors.toMap(CollegeClass::getCollegeClassId, e -> e));

        for (int i = 0; i < list.size(); i++) {
            StructurePersonnelImportDTO dto = list.get(i);
            int finalI = i;
            repeatUserList.forEach(e -> { //可能会出现多个重复的
                if (e.getUserId().equals(dto.getUserCode())) {
                    CollegeClass collegeClass = classKeyIdMap.get(e.getCollegeClassId());//重复绑定节点
                    erroeMessages.add("第" + (finalI + 2) + "行重复绑定"+ collegeClass.getCollegeName());
                }
            });
        }
        if (CollUtil.isNotEmpty(erroeMessages)) {
            throw new ServiceException("有重复绑定,重复行:"+StrUtil.join("\n", erroeMessages));
        }
        //5.写入数据库

        //a.获取用户数据 key 为账号 value 为id
        Map<String, Long> userMap = sysUserService.lambdaQuery()
                .in(SysUser::getUserName, list.stream().map(StructurePersonnelImportDTO::getUserCode).collect(Collectors.toList()))
                .list().stream().collect(Collectors.toMap(SysUser::getUserName, e -> e.getUserId()));
        //b.节点集合转换 key 为节点名称 value 为节点id
        Map<String, Long> collectKeyNameMap =  classList.stream().collect(Collectors.toMap(CollegeClass::getCollegeName, e -> e.getCollegeClassId()));
        List<InstituteClass> newDateList = new ArrayList<>();

        list.forEach(e->{
            InstituteClass data = new InstituteClass();
            data.setUserId(userMap.get(e.getUserCode()));
            data.setCollegeClassId(collectKeyNameMap.get(e.getCollegeName()));
            newDateList.add(data);
        });
        if (CollUtil.isNotEmpty(newDateList)){
            return instituteClassService.saveBatch(newDateList);
        }
        throw new ServiceException("没有需要绑定的数据");
    }

    /**
     * 绑定用户校验,是否存数据库当中,并且有角色
     * @param list 数据
     * @param sysRoleEnum 角色
     */
    private void checkUserName(List<StructurePersonnelImportDTO> list, SysRoleEnum sysRoleEnum) {
        //1.查询用户信息
        List<SysUser> userList = sysUserService.lambdaQuery().in(SysUser::getUserName, list.stream().map(StructurePersonnelImportDTO::getUserCode).collect(Collectors.toList())).list();
        if (CollUtil.isEmpty(userList)){
            throw new ServiceException("全部用户不存在");
        }
        //账号转为key 实体类转为value
        Map<String, SysUser> userMap = userList.stream().collect(Collectors.toMap(SysUser::getUserName, e -> e));
        //2.校验哪些用户不存在
        List<String> erroeMessages = new ArrayList<>();

        for (int i = 0; i < list.size(); i++) {
            //记录当行
            List<String> messages = new ArrayList<>();
            //绑定导入账号
            StructurePersonnelImportDTO dto = list.get(i);

            if(!userMap.containsKey(dto.getUserCode())){
                messages.add("第" + (i + 2) + "行的"+dto.getUserCode()+"用户不存在");
            }else{
                SysUser sysUser = userMap.get(dto.getUserCode());
                if(sysUser.getNickName() == null){
                    throw new ServiceException("第" + (i + 2) + "行的"+sysUser.getUserName()+"用户姓名为空,请先完善用户信息,不能进行导入");
                }else if(!sysUser.getNickName().equals(dto.getNickName())){
                    messages.add("第" + (i + 2) + "行的"+sysUser.getUserName()+"用户姓名与数据库不一致,无法导入,数据库姓名是:"+sysUser.getNickName());
                }
            }
            if (CollUtil.isNotEmpty(messages)) {
                erroeMessages.addAll(messages);
            }
        }
        if (CollUtil.isNotEmpty(erroeMessages)) {
            throw new ServiceException("以下用户不存在或者与数据数据不一致:"+CollUtil.join(erroeMessages,"\n"));
        }


        // 3. 校验哪些用户没有指定角色
        // a. 获取角色ID
        SysRole role = sysRoleService.getOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleKey, sysRoleEnum.getRoleKey()));
        if (role == null) {
            throw new ServiceException("角色" + sysRoleEnum.getRoleName() + "不存在");
        }
        Long roleId = role.getRoleId();

        // b. 收集所有用户的ID
        List<Long> userIds = userList.stream().map(SysUser::getUserId).collect(Collectors.toList());

        // c. 查询未关联角色的用户
        QueryWrapper<SysUser> queryWrapper = new QueryWrapper<>();
        queryWrapper.in("user_id", userIds);
        queryWrapper.apply("NOT EXISTS (SELECT 1 FROM sys_user_role sur WHERE sur.user_id = sys_user.user_id AND sur.role_id = {0})", roleId);
        List<SysUser> usersWithoutRole = sysUserService.list(queryWrapper);
        Set<String> missingRoleUserCodes = usersWithoutRole.stream()
                .map(SysUser::getUserName)
                .collect(Collectors.toSet());

        // d. 检查每个导入的用户是否缺少角色
        for (int i = 0; i < list.size(); i++) {
            StructurePersonnelImportDTO dto = list.get(i);
            List<String> messages = new ArrayList<>();
            // 新增角色校验
            if (missingRoleUserCodes.contains(dto.getUserCode())) {
                messages.add("第" + (i + 2) + "行的" + dto.getUserCode() + "用户未分配");
            }
            if (CollUtil.isNotEmpty(messages)) {
                erroeMessages.addAll(messages);
            }
        }
        if (CollUtil.isNotEmpty(erroeMessages)) {
            throw new ServiceException("以下用户未分配" + sysRoleEnum.getRoleName() + "角色:" + CollUtil.join(erroeMessages, "\n"));
        }

    }

    /**
     * 导入节点组织校验
     * @param list 数据
     * @param type 类型
     */
    private void checkNodeExist(List<StructurePersonnelImportDTO> list,NodeType type) {
        List<String> nodeName = list.stream().map(e -> e.getCollegeName()).collect(Collectors.toList());
        //查询存在节点
        List<CollegeClass> classList = lambdaQuery().in(CollegeClass::getCollegeName, nodeName)
                .eq(CollegeClass::getType, type.getCode())
                .list();
        //存在节点转为Map集合 key:nodeName value:CollegeClass
        Map<String, CollegeClass> map = classList.stream().collect(Collectors.toMap(CollegeClass::getCollegeName, e -> e));
        //错误信息
        List<String> erroeMessages = new ArrayList<>();
        for (int i =0; i < list.size(); i++){
            StructurePersonnelImportDTO dto = list.get(i);
            if(!map.containsKey(dto.getCollegeName())){
                erroeMessages.add("第" + (i + 2) + "行的"+dto.getCollegeName() + "不存在");
            }
        }
        if (CollUtil.isNotEmpty(erroeMessages)) {
            throw new ServiceException("以下学院或者班级不存在:"+StrUtil.join("\n", erroeMessages));
        }
    }

    /**
     * 数据读取并且校验不能为空
     * @param file
     * @return
     */
    private List<StructurePersonnelImportDTO> dataRead(MultipartFile file) {
        List<StructurePersonnelImportDTO> list = null;
        try {
            list = ExcelUtils.read(file, StructurePersonnelImportDTO.class);
        }catch (Exception e) {
            throw new ServiceException("exec解析失败");
        }
        //1.记录错误信息
        List<String> messages = new ArrayList<>();

        for (int i = 0; i < list.size(); i++) {
            StructurePersonnelImportDTO dto = list.get(i);
            List<String> rowMessages = new ArrayList<>();//记录行错写信息
            if (StrUtil.isBlank(dto.getUserCode())){
                rowMessages.add("工号或者学号");
            }
            if (StrUtil.isBlank(dto.getNickName())){
                rowMessages.add("名字");
            }
            if (StrUtil.isBlank(dto.getCollegeName())){
                rowMessages.add("学院或者班级");
            }
            if(CollUtil.isNotEmpty(rowMessages)){
                messages.add("第" + (i + 2) + "行："+CollUtil.join(rowMessages,","));
            }
        }
        if (CollUtil.isNotEmpty(messages)) {
            throw new ServiceException("数据不允许为空：" + CollUtil.join(messages, ","), 400);
        }
        //2.记录学号
        Set<String> userNameSet = new HashSet<>();
        for (int i = 0; i < list.size(); i++) {
            StructurePersonnelImportDTO dto = list.get(i);
            if(userNameSet.contains(dto.getUserCode())){
                messages.add("第" + (i + 2) + "行学号:"+dto.getUserCode());
            }
            userNameSet.add(dto.getUserCode());
        }
        if(CollUtil.isNotEmpty(messages)){
            throw new ServiceException("这些工号(学号)不可以有重复的,重复行:"+CollUtil.join(messages,";"));
        }
        return list;
    }

    @Override
    public List<TreeNodeUserVO> listUsersByNode(Long nodeId, NodeType nodeType, String userName, String nickName) {

        // 根据节点类型选择不同的关联表逻辑
        if (nodeType == NodeType.COLLEGE) { // C类型节点
            List<TreeNodeUserVO> userVOS = baseMapper.selectInstituteUsers(nodeId, userName, nickName);
            return CollUtil.isEmpty(userVOS)? Collections.emptyList():userVOS;
        } else { // G类型节点
            List<TreeNodeUserVO> userVOS = baseMapper.selectTeacherAndStudents(nodeId, userName, nickName);
            return CollUtil.isEmpty(userVOS)? Collections.emptyList():userVOS;
        }
    }

    @Override
    public AnnuHeadCount selecyYearlyNumberByNodeIdAndYearlyId(Long nodeId, Long yearlyId) {
        //1.查询节点
        CollegeClass node = this.getById(nodeId);
        if(node == null){
            throw new ServiceException("节点不存在");
        }else if(!( NodeType.COLLEGE== NodeType.fromCode(node.getType()) || NodeType.MAJOR == NodeType.fromCode(node.getType()))){
            throw new ServiceException("节点类型有误,可以查询节点类型:"+NodeType.COLLEGE.getDescription()+"和"+NodeType.MAJOR.getDescription());
        }
        //2.查询年份
        AnnuPrize yearly = annuPrizeService.getById(yearlyId);
        if(yearly == null){
            throw new ServiceException("年份不存在");
        }
        //3.根据节点id和年份id查询
        AnnuHeadCount headCount = annuHeadCountService.getOne(
                new LambdaQueryWrapper<AnnuHeadCount>()
                        .eq(AnnuHeadCount::getCollegeClassId, node.getCollegeClassId())
                        .eq(AnnuHeadCount::getAnnuPrizeId, yearlyId)
                        .eq(AnnuHeadCount::getCountType, node.getType())
        );
        if(headCount == null){
            throw new ServiceException("该节点下没有该年份的数据");
        }
        //6.返回数据
        return headCount;
    }

    @Override
    public boolean isNodeBelongsToUser(Long nodeId) {

        //判断当前用户是不是管理员
        //1.判断是不是管理员
        if (hasRole(SysRoleEnum.ADMIN, SysRoleEnum.QU_ADMIN)){
            return true;
        }

        //用户id
        Long userId = SecurityUtils.getUserId();
        // 获取学院路径所有节点
        List<CollegeClass> instituteNodes = baseMapper.getInstituteLinkNodeByUserId(userId);
        // 获取教师路径所有节点
        List<CollegeClass> teacherNodes = baseMapper.getTeacherLinkNodeByUserId(userId);

        // 检查节点是否存在于任一集合中
        return instituteNodes.stream().anyMatch(n -> n.getCollegeClassId().equals(nodeId)) ||
                teacherNodes.stream().anyMatch(n -> n.getCollegeClassId().equals(nodeId));
    }
    public boolean isNodeBelongsToTeacher(Long nodeId){
        if (hasRole(SysRoleEnum.ADMIN, SysRoleEnum.QU_ADMIN)){
            return true;
        }
        //用户id
        Long userId = SecurityUtils.getUserId();
        // 获取教师路径所有节点
        List<CollegeClass> instituteNodes = baseMapper.getTeacherLinkNodeByUserId(userId);
        return instituteNodes.stream().anyMatch(n -> n.getCollegeClassId().equals(nodeId));
    }

    @Override
    public boolean isNodeBelongsToCollegeUser(Long nodeId) {
        //判断当前用户是不是管理员
        //1.判断是不是管理员
        if (hasRole(SysRoleEnum.ADMIN, SysRoleEnum.QU_ADMIN)){
            return true;
        }
        //用户id
        Long userId = SecurityUtils.getUserId();
        // 获取学院路径所有节点
        List<CollegeClass> instituteNodes = baseMapper.getInstituteLinkNodeByUserId(userId);
        // 检查节点是否存在于任一集合中
        return instituteNodes.stream().anyMatch(n -> n.getCollegeClassId().equals(nodeId));
    }

    public static YearlyNumberVo toYearlyNumberVoForAnnuHeadCount(AnnuHeadCount annuHeadCount) {
        if (annuHeadCount == null) {
            return null;
        }
        YearlyNumberVo yearlyNumberVo = new YearlyNumberVo();
        yearlyNumberVo.setTotal(annuHeadCount.getTotal());
        yearlyNumberVo.setWinningTotal(annuHeadCount.getWinningTotal());
        yearlyNumberVo.setCountWinningTotal(annuHeadCount.getCountWinningTotal());
        yearlyNumberVo.setUseWinningTotal(annuHeadCount.getUseWinningTotal());
        yearlyNumberVo.setGrandPrize(annuHeadCount.getGrandPrize());
        yearlyNumberVo.setFirstPrize(annuHeadCount.getFirstPrize());
        yearlyNumberVo.setSecondPrize(annuHeadCount.getSecondPrize());
        yearlyNumberVo.setThirdPrize(annuHeadCount.getThirdPrize());
        return yearlyNumberVo;
    }

    @Override
    public Long getStudentCountByNodeId(Long nodeId, NodeType nodeType) {
        //1.获取节点判断是否存在
        CollegeClass byId = this.getById(nodeId);
        if(byId == null){
            throw new ServiceException("节点不存在");
        }
        if (nodeType != NodeType.fromCode(byId.getType())) {
            throw new ServiceException("你查询类型节点和数据库存在类型节点不一致");
        }
        if(nodeType == NodeType.CLASS){
            //查询当前班级绑定多少人
            return studentClassService.lambdaQuery()
                    .eq(StudentClass::getCollegeClassId, nodeId)
                    .count();
        }else{
            return baseMapper.getStudentCountByNodeId(nodeId);
        }
    }

    @Override
    public List<TreeNode> getTreeNode() {
        //1.判断是不是管理员
        if (hasRole(SysRoleEnum.ADMIN, SysRoleEnum.QU_ADMIN)){
            //管理员获取全部节点
            return MyTreeUtil.buildTree(this.getALLNode());
        }
        //2.不是管理员，获取对应节点
        return this.getOwnAllNode();
    }

    @Override
    public List<TreeNode> getAwardsNumberNode(Long annuPrizeId) {
        //获取用户当前拥有的节点
        List<TreeNode> treeNode = this.getTreeNode();
        if(CollUtil.isEmpty(treeNode)){
            return Collections.emptyList();
        }
        //递归去除班级节点
        for (TreeNode node : treeNode){
            recursionRemoveClassNode(node);
        }
        //获取当前年份
        AnnuPrize annuPrize = annuPrizeService.getById(annuPrizeId);
        if (annuPrize == null){
            throw new ServiceException("当前评奖年度不存在或已过期");
        }
        //获取当前年份节点
        JSONArray array = JSONUtil.parseArray(annuPrize.getNodeId());
        List<Long> nodeIdList = JSONUtil.toList(array, Long.class);
        //获取当前年份节点下的节点
//        return pruneTree(treeNode, nodeIdList);
        pruneTree(treeNode, nodeIdList);
        return treeNode;
    }



    /**
     * 对树形结构进行剪枝，仅对年级类型进行剪枝操作：
     * 如果当前节点类型为 "Y" 且 id 不在允许集合 allowedYearIds 中，
     * 则将该节点移除。
     *
     * @param nodes         当前树节点集合
     * @param allowedYearIds 允许保留的年级节点id集合
     */
    public void pruneTree(List<TreeNode> nodes, List<Long> allowedYearIds) {
        if (nodes == null || nodes.isEmpty()) {
            return;
        }
        // 使用迭代器删除集合中的元素
        Iterator<TreeNode> iterator = nodes.iterator();
        while (iterator.hasNext()) {
            TreeNode node = iterator.next();
            // 如果是年级节点，并且不在允许列表中则移除
            if ("Y".equals(node.getType())) {
                if (!allowedYearIds.contains(node.getId())) {
                    iterator.remove();
                    // 如果剪枝，则不需要继续遍历其子节点
                    continue;
                }
            }
            // 递归处理子节点
            pruneTree(node.getChildren(), allowedYearIds);
        }
    }



    /**
     * 递归移除特定类型的节点下的子节点<br>
     * 本函数的目的是遍历树结构，根据节点类型清除节点下的子节点信息<br>
     *
     * @param node 当前遍历的树节点<br>
     *          该参数是遍历树结构时传递的当前节点，函数将检查此节点并递归处理其子节点
     */
    private void recursionRemoveClassNode(TreeNode node){
        //结束条件
        if (node == null ||  CollUtil.isEmpty(node.getChildren())){
            return;
        }
        for (TreeNode child : node.getChildren()) {
            if (NodeType.fromCode(node.getType()) == NodeType.MAJOR){
                node.setChildren(null);
            }
            recursionRemoveClassNode(child);
        }

    }

    @Override
    public List<TreeNode> getOwnAllNode() {
        //1.调用mapp方法从老师组和学院获取对应节点
        Long userId = SecurityUtils.getUserId();
        List<CollegeClass> node1 = baseMapper.getInstituteLinkNodeByUserId(userId);//学院组
        List<CollegeClass> node2 = baseMapper.getTeacherLinkNodeByUserId(userId);//老师组
        if (CollUtil.isNotEmpty(node1) || CollUtil.isNotEmpty(node2)) {
            //去重
            // 合并两个列表并根据 collegeClassId 去重
            List<CollegeClass> mergedList = new ArrayList<>(node1);
            mergedList.addAll(node2);

            List<CollegeClass> distinctList = mergedList.stream()
                    // 使用Map特性去重,vlaue存在实体类,
                    .collect(Collectors.toMap(CollegeClass::getCollegeClassId, c -> c, (c1, c2) -> c1))
                    // 转换为List
                    .values()
                    .stream()
                    .collect(Collectors.toList());
            return MyTreeUtil.buildTree(distinctList);
        }
        return Collections.emptyList();
    }

    @Override
    public List<CollegeClass>  getALLNode() {
        List<CollegeClass> collegeClasses = baseMapper.getALLNode();
        return collegeClasses;
    }

    @Override
    @Transactional
    public Response createClass(CreateClassDto createClassDto) {
        if (!hasRole(SysRoleEnum.ADMIN, SysRoleEnum.QU_ADMIN)) {
            throw new ServiceException("只有管理员拥有创建班级的权限", 400);
        }
        if (!dictDataService.checkDictData(createClassDto.getCollegeVlaue(), DictTypeConstant.COLLEGE)) {
            throw new ServiceException("学院不存在", 400);
        }
        LambdaQueryWrapper<CollegeClass> wrapper = Wrappers.lambdaQuery(CollegeClass.class)
                .eq(CollegeClass::getCollegeName, createClassDto.getCollegeName());
        if (this.getOne(wrapper) != null) {
            throw new ServiceException("班级名称已存在，不可重复", 400);
        }

        CollegeClass collegeClass = BeanCopyUtils.copyBean(createClassDto, CollegeClass.class);
        // 保存并返回结果
        try {
            this.save(collegeClass);
        }
        catch (Exception e) {
            log.error("保存班级失败", e);
            return Response.error("保存班级失败");
        }
        return Response.success("保存班级成功");
    }

    @Override
    public PageDTO<CollegeClassVo> exportClass(CollegeClassDto collegeClassDto) {
        //查询学院字典数据
//        Map<String, String> dictMap = dictDataService.lambdaQuery().eq(DictData::getDictType, DictTypeConstant.COLLEGE)
//                .eq(DictData::getStatus, "0").list()
//                .stream().collect(Collectors.toMap(DictData::getDictValue, DictData::getDictLabel));
        //分页查询
        Page<CollegeClass> page = collegeClassDto.toMpPage();
        //构建查询条件和分页对象
        LambdaQueryWrapper<CollegeClass> wrapper = Wrappers.lambdaQuery(CollegeClass.class)
                .like(StringUtils.isNotBlank(collegeClassDto.getCollegeName()), CollegeClass::getCollegeName, collegeClassDto.getCollegeName());
//                .eq(collegeClassDto.getCollegeVlaue() != null, CollegeClass::getCollegeVlaue, collegeClassDto.getCollegeVlaue());
        //执行分页查询
        this.page(page, wrapper);
        //查询班级学生人数
        Map<Long, Integer> studentCountMap;
        if (CollUtil.isNotEmpty(page.getRecords())) {
            Set<Long> classIds = page.getRecords().stream().map(CollegeClass::getCollegeClassId).collect(Collectors.toSet());
            studentCountMap = studentClassService.lambdaQuery().in(StudentClass::getCollegeClassId, classIds)
                    .list().stream().collect(Collectors.groupingBy(StudentClass::getCollegeClassId, Collectors.summingInt(e -> 1)));
        } else {
            studentCountMap = new HashMap<>();
        }
        return PageDTO.of(page, e -> {
            CollegeClassVo classVo = BeanCopyUtils.copyBean(e, CollegeClassVo.class);
//            classVo.setCollegeLabel(dictMap.get(StrUtil.toString(e.getCollegeVlaue())));
            classVo.setStudentNum(studentCountMap.getOrDefault(e.getCollegeClassId(), 0));
            classVo.setCreateTime(DateUtil.formatDateTime(e.getCreateTime()));
            return classVo;
        });
    }

    @Override
    @Transactional
    public String importTeacherStudent(MultipartFile file) {
        if (!hasRole(SysRoleEnum.ADMIN, SysRoleEnum.QU_ADMIN)) {
            throw new ServiceException("只有管理员拥有导入学生老师数据的权限", 400);
        }
        List<TeacherStudentDto> tsDtos;
        try {
            tsDtos = ExcelUtils.read(file, TeacherStudentDto.class);
        } catch (IOException e) {
            throw new ServiceException("解析excel出错", 400);
        }
        if (CollUtil.isEmpty(tsDtos)) {
            throw new ServiceException("excel数据不可为空", 400);
        }
        // 校验每一行数据是否有字段缺失，缺少则需要提示具体哪一行，缺了什么字段
        checkEachRowFieldMissing(tsDtos);
        // 查询班级
        List<CollegeClass> collegeClasses = selectCollegeClasses(tsDtos);
        // key:班级名字 value:班级id
        Map<String, Long> collegeNameMap = collegeClasses.stream().collect(Collectors.toMap(CollegeClass::getCollegeName, CollegeClass::getCollegeClassId));
        // 查询学生老师user数据
        List<SysUser> sysUsers = selectStuTeaUsers(tsDtos);
        Map<String, Long> userNameMap = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserName, SysUser::getUserId));
        // 校验学生老师的userName存在与否，以及填写的姓名是否正确，以及学生、老师是否有对应的权限
        checkStudentTeacherRole(sysUsers, tsDtos);
        // 校验学生、老师班级对照表数据是否重复
        checkDuplicate(tsDtos);
        // 校验学生只能绑定一个班级
        checkStudentInOneClass(collegeNameMap, userNameMap, tsDtos);
        //校验绑定班级只能绑定一个老师不能重复绑定多个老师,所以绑定老师的
//        checkTeacherInOneClass(collegeNameMap);
        // 写入学生、老师班级对照表
        return saveStudentTeacherClass(tsDtos, collegeNameMap, userNameMap);
    }

    @Override
    @Transactional
    public void batchDeleteTeacherStudent(BatchDeleteStudentTeacherDto deleteDto) {
        if (deleteDto == null) {
            throw new ServiceException("请求数据不可为空", 400);
        }
        if (CollUtil.isEmpty(deleteDto.getUserIds())) {
            throw new ServiceException("userId不可为空", 400);
        }
        if (deleteDto.getCollegeClassId() == null) {
            throw new ServiceException("班级id不可为空", 400);
        }
        if (deleteDto.getIsStudent() == null) {
            throw new ServiceException("是否为学生标识不可为空", 400);
        }
        if (!hasRole(SysRoleEnum.ADMIN, SysRoleEnum.QU_ADMIN)) {
            throw new ServiceException("只有管理员拥有删除学生老师数据的权限", 400);
        }
        if (0 == deleteDto.getIsStudent()) {
            // 检查不存在的学生userId
            checkNotExistStudentIds(deleteDto.getCollegeClassId(), deleteDto.getUserIds());
            // 删除
            LambdaQueryWrapper<StudentClass> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(StudentClass::getCollegeClassId, deleteDto.getCollegeClassId())
                    .in(StudentClass::getUserId, deleteDto.getUserIds());
            studentClassService.remove(wrapper);
        } else if (1 == deleteDto.getIsStudent()) {
            // 检查不存在的老师userId
            checkNotExistTeacherIds(deleteDto.getCollegeClassId(), deleteDto.getUserIds());
            // 删除
            LambdaQueryWrapper<TeacherClass> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(TeacherClass::getCollegeClassId, deleteDto.getCollegeClassId())
                    .in(TeacherClass::getUserId, deleteDto.getUserIds());
            teacherClassService.remove(wrapper);
        } else {
            throw new ServiceException("是否为学生字段值只能为0或1", 400);
        }
    }

    @Override
    public CollegeClassDetailVo queryClassTeacherStudents(Long collegeClassId, String teacherUserName, String teacherNickName,
                                                          Integer teacherPageNum, Integer teacherPageSize, String studentUserName,
                                                          String studentNickName, Integer studentPageNum, Integer studentPageSize) {
        Assert.notNull(collegeClassId, () -> new ServiceException("班级id不可为空", 400));
        Assert.notNull(teacherPageNum, () -> new ServiceException("老师页码不可为空", 400));
        Assert.notNull(teacherPageSize, () -> new ServiceException("老师页大小不可为空", 400));
        Assert.notNull(studentPageNum, () -> new ServiceException("学生页码不可为空", 400));
        Assert.notNull(studentPageSize, () -> new ServiceException("学生页大小不可为空", 400));
        if (!hasRole(SysRoleEnum.ADMIN, SysRoleEnum.QU_ADMIN)) {
            throw new ServiceException("只有管理员拥有查看班级数据的权限", 400);
        }
        CollegeClass collegeClass = this.getById(collegeClassId);
        if (collegeClass == null) {
            throw new ServiceException("班级不存在", 400);
        }
        // 查询老师、学生列表
        Page<SysUserVo> teacherPages = selectTeacherVos(collegeClassId, teacherUserName, teacherNickName, teacherPageNum, teacherPageSize);
        Page<SysUserVo> studentPages = selectStudentVos(collegeClassId, studentUserName, studentNickName, studentPageNum, studentPageSize);
        // 设置班级、学院、用户状态等信息
        setUserInfo(collegeClass, teacherPages, studentPages);
        // 返回结果
        CollegeClassDetailVo vo = new CollegeClassDetailVo();
        vo.setCollegeClassId(collegeClassId);
        vo.setCollegeName(collegeClass.getCollegeName());
        vo.setTeachers(teacherPages);
        vo.setStudents(studentPages);
        return vo;
    }

    @Override
    public boolean getBatchBinding(HttpServletResponse response) {
        try {
            ExcelUtils.write(response, "组织批量导入模板", "模板", StructurePersonnelImportDTO.class, new  ArrayList<>());
        } catch (IOException e) {
            return false;
        }
        return true;
    }

    @Override
    @Transactional
    public boolean updateNode(NodeUpdateRequest request) {
        //1.节点要存在
        CollegeClass byId = this.getById(request.getNodeId());
        if (byId == null) {
            throw new ServiceException("节点不存在");
        }
        byId.setCollegeName(request.getCollegeName());
        return  this.updateById(byId);
    }

    @Override
    public PageDTO<AnnuPrizeApplyRank> getMajorRanking(MajorRanDto dto) {
        //校验参数,并且校验当节点是否属于当前用户
        CollegeClass node = checkNodeIdAndYearlyId(dto.getNodeId(), dto.getYearlyId());
        //1.查询申请表
        PageDTO<AnnuPrizeApplyRank> dtoResult =  getApplyRanking(dto, node);
        List<AnnuPrizeApplyRank> list = dtoResult.getList();
        //2.根据申请表查询成绩表 key:申请表id value:成绩表List集合
        Map<Long,List<Scores>> scoreMap= getScoreRanking(list);
        //3.根据用户id查询用户表
        Map<Long, SysUser> userMap = getUserRanking(list);
        //3.数据封装
        wrapAnnuPrizeApplyRank(list, scoreMap, userMap);

        return dtoResult;
    }

    /**
     * 数据封装
     * @param list 申请表(视图表)
     * @param scoreMap 成绩表
     * @param userMap 用户表
     */
    private void wrapAnnuPrizeApplyRank(List<AnnuPrizeApplyRank> list, Map<Long, List<Scores>> scoreMap, Map<Long, SysUser> userMap) {
        List<AnnuPrizeApplyRank> voList = list.stream()
                .map(e -> {
                    //1.基本信息
//                    MajorRankVo vo = toMajorRankVoForAnnuPrizeApply(e);
                    //2.成绩信息
                    List<ScoresVo> scoresVoList = toScoresList(scoreMap.get(e.getAnnuPrizeApplyId()));
                    e.setScoresList(scoresVoList);
                    //3.账号和项目
                    //todo 没有数据先注释
                    e.setUserName(userMap.get(e.getStudnetUserId()).getUserName())
                            .setNickName(userMap.get(e.getStudnetUserId()).getNickName());
                    return e;
                }).collect(Collectors.toList());
        //4.把排序转为奖项排名
        Map<Long, Map<Long, List<AnnuPrizeApplyRank>>> groupedResult = voList.stream()
                .collect(
                        Collectors.groupingBy(
                                AnnuPrizeApplyRank::getMajorId,           // 第一级分组：按 majorId
                                Collectors.groupingBy(             // 第二级分组：按 annuPrizeId
                                        AnnuPrizeApplyRank::getAnnuPrizeId
                                )
                        )
                );
        //4.1遍历分组好的,进行封装
        groupedResult.forEach((majorId, innerMap) -> {
            innerMap.forEach((annuPrizeId, MajorRankVoList) -> {
                // 调用你的方法，传入 List<MajorRankVo>
                    Map<String, String> map = annuHeadCountMapper.selectPrizeCounts(MajorRankVoList.get(0).getMajorId(), MajorRankVoList.get(0).getAnnuPrizeId());

                //4.2封装获取等级
                assignAwardLevels(MajorRankVoList,map);

            });
        });
    }

    /**
     * 根据学分绩点排名动态分配获奖等级<br><br>
     *
     * @param list 待处理的学生列表（可能包含null的creditRank）
     * @param awardQuotas 奖项名额配置映射表，包含四个奖项的字符串形式名额数量<br><br>
     *
     * 实现逻辑：<br>
     * 1. 数据校验阶段<br>
     *    - 检查creditRank重复值，存在重复立即抛出异常<br>
     *    - 过滤无效数据（creditRank为null的记录不参与评奖）<br><br>
     *
     * 2. 数据准备阶段<br>
     *    - 将有效creditRank按升序排序（数值越小排名越前）<br>
     *    - 解析四个奖项的名额配置（特等/一等/二等/三等奖）<br>
     *
     * 3. 核心分配算法<br>
     *    - 动态计算各奖项实际区间（特等奖：1~grand，一等奖：grand+1~grand+first，依此类推）<br>
     *    - 逐个处理排序后的学生记录：<br>
     *      a. 根据当前creditRank判断所处奖项区间<br>
     *      b. 优先匹配剩余名额的高等级奖项<br>
     *      c. 标记获奖等级并扣除对应名额<br>
     *      d. 超出所有奖项区间的标记为"无"<br><br>
     *
     * 4. 后续处理<br>
     *    - 保持原始列表顺序（仅修改awardLevel属性）<br>
     *    - 处理creditRank为null的记录（保持awardLevel为null）<br><br>
     *
     * 特殊处理说明：<br>
     * - 支持creditRank不连续情况（如存在数值间隔或最小值大于1）<br>
     * - 严格按creditRank数值大小分配（不考虑实际人数缺口）<br>
     * - 当creditRank超过所有奖项区间时标记为"无"<br>
     * - 原始列表顺序不影响最终结果（内部使用排序副本处理）<br>
     *
     * @throws IllegalArgumentException 当检测到重复creditRank时抛出
     * @throws NumberFormatException 当奖项名额配置包含非数字内容时抛出
     */
    public void assignAwardLevels(List<AnnuPrizeApplyRank> list, Map<String, String> awardQuotas) {
        //补充bug校验
        AnnuPrizeApplyRank selectData= list.get(0);
        if (selectData != null){
            CollegeClass node  = this.getById(selectData.getMajorId());
            CollegeClass parentNode = this.getById(node.getParentId());
            if(awardQuotas == null || CollUtil.isEmpty(awardQuotas)){
                throw new ServiceException("查看的节点:"+parentNode.getCollegeName()+"下的节点:"+node.getCollegeName()+"的奖项名额配置为空,当前节点查到的数据为脏数据,申请表和获奖人数同时存在,请联系管理员");
            }
        }


        // ====== 第一阶段：数据校验 ======
        // 使用HashSet检测重复的creditRank
        Set<Long> rankSet = new HashSet<>();
        for (AnnuPrizeApplyRank vo : list) {
            Long rank = vo.getCreditRank();
            if (rank != null && !rankSet.add(rank)) {
                throw new ServiceException("存在重复的creditRank: " + rank);
            }
        }
        // ====== 第二阶段：数据预处理 ======
        // 过滤无效数据并按creditRank升序排序
        List<AnnuPrizeApplyRank> temp = new ArrayList<>(list);
        List<AnnuPrizeApplyRank> sortedList = list.stream()
                .filter(vo -> {
                    if(vo.getCreditRank() != null){
                        return true;
                    }else {
                        vo.setAwardLevel("无获奖");
                        return false;
                    }
                })
                .sorted(Comparator.comparingLong(AnnuPrizeApplyRank::getCreditRank))
                .collect(Collectors.toList());

        // 解析奖项名额配置（字符串转整型）
        int grand = Integer.parseInt(awardQuotas.getOrDefault("grand_prize", "0"));
        int first = Integer.parseInt(awardQuotas.getOrDefault("first_prize", "0"));
        int second = Integer.parseInt(awardQuotas.getOrDefault("second_prize", "0"));
        int third = Integer.parseInt(awardQuotas.getOrDefault("third_prize", "0"));

        // ====== 第三阶段：动态分配算法 ======
        // 初始化奖项配置数组（索引0:特等奖，1:一等奖...）
        int[] ranges = {grand, first, second, third};
        String[] awards = {"特等奖", "一等奖", "二等奖", "三等奖"};
        int[] remaining = Arrays.copyOf(ranges, ranges.length); // 剩余名额跟踪数组

        for (AnnuPrizeApplyRank vo : sortedList) {
            long rank = vo.getCreditRank();
                    boolean isAssigned = false;
            int currentThreshold = 0; // 当前奖项区间的起始阈值

            // 遍历四个奖项进行匹配
            for (int i = 0; i < ranges.length; i++) {
                currentThreshold += ranges[i]; // 计算当前奖项的最大rank阈值
                // 判断是否在区间内且有名额
                if (rank <= currentThreshold && remaining[i] > 0) {
                    vo.setAwardLevel(awards[i]);
                    remaining[i]--;    // 扣除已用名额
                    isAssigned = true; // 标记已分配
                    break;
                }
            }

            // 未匹配任何奖项区间的情况
            if (!isAssigned) {
                vo.setAwardLevel("无");
            }
        }

        // ====== 第四阶段：处理特殊记录 ======
        // creditRank为null的记录保持awardLevel为null
//        list.stream()
//                .filter(vo -> vo.getCreditRank() == null)
//                .forEach(vo -> vo.setAwardLevel(null));
    }


//
//    public void assignAwardLevels(List<MajorRankVo> list, Map<String, String> awardQuotas) {
//    /* 处理逻辑说明：
//       1. creditRank处理规则：
//          - null值不参与评奖，保持awardLevel=null
//          - 非null值必须唯一，否则抛出异常
//          - 数值越小排名越前（即使存在间隔，如[5,6,8]对应实际排名1,2,3）
//          - 实际排名按自然数顺序从1开始递增，不关注原始creditRank数值间隔
//
//       2. 奖项分配规则：
//          - 按特等->一等->二等->三等奖顺序分配
//          - 每个奖项独立分配，用完即止
//          - 未分配到奖项的设置为"无"
//
//       3. 特殊处理：
//          - 当creditRank存在间隔时，按实际排名顺序分配
//          - 当名额不足时自动截断后续奖项
//          - 所有数值转换使用安全转换逻辑
//    */
//
//        // 1. 校验creditRank唯一性
//        Set<Long> rankSet = new HashSet<>();
//        for (MajorRankVo vo : list) {
//            Long rank = vo.getCreditRank();
//            if (rank != null) {
//                if (rankSet.contains(rank)) {
//                    throw new IllegalArgumentException("重复的creditRank值: " + rank);
//                }
//                rankSet.add(rank);
//            }
//        }
//
//        // 2. 分离有效数据并排序（按creditRank自然顺序）
//        List<MajorRankVo> validList = list.stream()
//                .filter(vo -> vo.getCreditRank() != null)
//                .sorted(Comparator.comparingLong(MajorRankVo::getCreditRank))
//                .collect(Collectors.toList());
//
//        // 3. 解析奖项配额（带容错处理）
//        int grand = safeParse(awardQuotas.get("grand_prize"));
//        int first = safeParse(awardQuotas.get("first_prize"));
//        int second = safeParse(awardQuotas.get("second_prize"));
//        int third = safeParse(awardQuotas.get("third_prize"));
//
//        // 4. 按实际排名分配奖项（与creditRank数值无关）
//        int currentIndex = 0;
//        // 特等奖分配（实际排名1~grand）
//        currentIndex = distributeAward(validList, currentIndex, grand, "特等奖");
//        // 一等奖分配（实际排名grand+1 ~ grand+first）
//        currentIndex = distributeAward(validList, currentIndex, first, "一等奖");
//        // 二等奖分配（实际排名grand+first+1 ~ ...）
//        currentIndex = distributeAward(validList, currentIndex, second, "二等奖");
//        // 三等奖分配
//        currentIndex = distributeAward(validList, currentIndex, third, "三等奖");
//
//        // 5. 处理未获奖情况
//        for (int i = currentIndex; i < validList.size(); i++) {
//            validList.get(i).setAwardLevel("无");
//        }
//
//        // 6. 处理原始列表中creditRank为null的记录
//        list.stream()
//                .filter(vo -> vo.getCreditRank() == null)
//                .forEach(vo -> vo.setAwardLevel(null));
//    }
//
//    // 安全数值转换（处理非数字、null等异常情况）
//    private int safeParse(String value) {
//        try {
//            return Integer.parseInt(value != null ? value : "0");
//        } catch (NumberFormatException e) {
//            return 0;
//        }
//    }
//
//    // 奖项分配核心逻辑（带注释说明）
//    private int distributeAward(List<MajorRankVo> list, int start, int quota, String award) {
//    /*
//    参数说明：
//    - list: 已排序的有效数据列表（creditRank非null）
//    - start: 当前分配起始索引（对应实际排名start+1）
//    - quota: 本奖项名额数
//    - award: 奖项名称
//
//    处理规则：
//    1. 实际排名从1开始，索引0对应实际排名1
//    2. 分配名额不超过剩余可用数量
//    3. 返回下一个奖项的起始索引
//    */
//
//        int end = Math.min(start + quota, list.size());
//        for (int i = start; i < end; i++) {
//            list.get(i).setAwardLevel(award);
//        }
//        return end;
//    }
//


/*    *//**
     * 为专业排名列表分配获奖等级<br><br>
     *
     * @param list 待处理的专业排名列表（原始顺序为乱序）
     * @param awardQuotas 包含四个奖项名额的Map，key需对应数据库字段：<br>
     *                    grand_prize（特等奖）、first_prize（一等奖）、<br>
     *                    second_prize（二等奖）、third_prize（三等奖）<br><br><br>
     *
     * 执行流程：<br>
     * 1. 校验creditRank唯一性<br>
     * 2. 过滤并排序有效数据<br>
     * 3. 按优先级分配奖项名额<br>
     * 4. 处理未获奖和无效数据<br><br>
     *
     * 逻辑规则：<br>
     * - creditRank为null的记录不会占用名额，最终awardLevel保持null<br>
     * - 相同creditRank会抛出IllegalArgumentException<br>
     * - 奖项分配顺序：特等->一等->二等->三等奖<br>
     * - 名额用尽后显示"无"<br>
     *//*
    public void assignAwardLevels(List<MajorRankVo> list, Map<String, String> awardQuotas) {
        // ==== 1. 数据校验阶段 ====
        // 使用HashSet检测重复的creditRank
        Set<Long> creditRanks = new HashSet<>();
        for (MajorRankVo vo : list) {
            Long rank = vo.getCreditRank();
            if (rank != null) {
                // 发现重复立即抛出业务异常
                if (creditRanks.contains(rank)) {
                    throw new IllegalArgumentException("成绩排名重复异常，冲突值：" + rank);
                }
                creditRanks.add(rank);
            }
        }

        // ==== 2. 数据预处理阶段 ====
        // 过滤无效数据并排序（creditRank升序排列）
        List<MajorRankVo> sortedList = list.stream()
                .filter(vo -> vo.getCreditRank() != null)  // 排除不参与评奖的记录
                .sorted(Comparator.comparingLong(MajorRankVo::getCreditRank))  // 按排名升序排列
                .collect(Collectors.toList());

        // ==== 3. 名额分配阶段 ====
        // 解析各奖项名额配置（注意处理无效数值，此处默认转为0）
        int[] quotas = {
                Integer.parseInt(awardQuotas.getOrDefault("grand_prize", "0")),  // 特等奖名额
                Integer.parseInt(awardQuotas.getOrDefault("first_prize", "0")),  // 一等奖名额
                Integer.parseInt(awardQuotas.getOrDefault("second_prize", "0")), // 二等奖名额
                Integer.parseInt(awardQuotas.getOrDefault("third_prize", "0"))   // 三等奖名额
        };

        String[] awards = {"特等奖", "一等奖", "二等奖", "三等奖"}; // 奖项名称数组
        int currentIndex = 0; // 当前分配位置指针

        // 按奖项优先级循环分配名额
        for (int i = 0; i < awards.length; i++) {
            final int endIndex = Math.min(currentIndex + quotas[i], sortedList.size());
            // 分配当前奖项区间内的记录
            for (int j = currentIndex; j < endIndex; j++) {
                sortedList.get(j).setAwardLevel(awards[i]);
            }
            currentIndex = endIndex; // 移动指针到下一个起始位置
        }

        // ==== 4. 处理未获奖情况 ====
        // 分配剩余未处理的记录为"无"
        while (currentIndex < sortedList.size()) {
            sortedList.get(currentIndex++).setAwardLevel("无");
        }

        // ==== 5. 处理特殊数据 ====
        // 设置creditRank为null的记录状态
        list.stream()
                .filter(vo -> vo.getCreditRank() == null)
                .forEach(vo -> vo.setAwardLevel(null)); // 保持null状态
    }*/


//    private int assignAward(List<MajorRankVo> list, int startIndex, int quota, String award) {
//        int end = Math.min(startIndex + quota, list.size());
//        for (int i = startIndex; i < end; i++) {
//            list.get(i).setAwardLevel(award);
//        }
//        return end;
//    }

    /**
     * 根据当前节点ID和目标节点类型，查找当前节点下的子节点
     *
     * @param currentId 当前节点ID，用于查找当前节点
     * @param targetType 目标节点类型，表示要查找的子节点的类型
     * @return 返回符合目标节点类型的子节点列表
     * @throws ServiceException 如果当前节点不存在或目标节点类型不合法，则抛出服务异常
     */
    @Override
    public List<CollegeClass> findChildren(Long currentId, NodeType targetType) {
        // 获取当前节点信息
        CollegeClass currentNode = getById(currentId);
        if (currentNode == null) {
            throw new ServiceException("当前节点不存在");
        }

        // 根据当前节点的type获取枚举类型
        NodeType currentNodeType = NodeType.fromCode(currentNode.getType());

        // 校验只能查询下级子节点：目标节点层级必须大于当前节点层级
        if (targetType.getLevel() <= currentNodeType.getLevel()) {
            throw new ServiceException("只能查询下级子节点，不能查询当前节点及父节点");
        }

        // 调用递归查询SQL，注意SQL会包含当前节点（如果符合目标类型），这里做过滤
        List<CollegeClass> list = baseMapper.selectSubNodes(currentId, String.valueOf(targetType.getCode()));

        // 过滤掉当前节点（以防当前节点类型与目标类型相同时被返回）
        return list.stream()
                .filter(node -> !node.getCollegeClassId().equals(currentId))
                .collect(Collectors.toList());
    }

    @Override
    public void checkListUsersByNode(Long nodeId, NodeType nodeType, String userName, String nickName) {
        // 参数校验
        if (NodeType.COLLEGE != nodeType && NodeType.CLASS != nodeType) {
            throw new ServiceException("节点类型参数错误,节点类型只能是 C或者G");
        }
        if (nodeId == null || nodeId <= 0) {
            throw new ServiceException("节点id参数错误");
        }
        //todo 权限校验,判断当前id属不属于用户自己,实现方法,获取用户全部节点,进行判断
        if(!this.isNodeBelongsToUser(nodeId)){
            throw new ServiceException("您不属于该节点,没有权限查看");
        }
    }


    /**
     * 根据用户id查询用户表
     * @param list
     * @return map key:用户id value:用户信息
     */
    private Map<Long, SysUser> getUserRanking(List<AnnuPrizeApplyRank> list) {
        List<Long> ids = list.stream().map(e -> e.getStudnetUserId()).collect(Collectors.toList());
        if (CollUtil.isEmpty(ids)) {
            return new HashMap<>();
        }
        return sysUserService.lambdaQuery().in(SysUser::getUserId, ids).list().stream()
                .collect(Collectors.toMap(SysUser::getUserId, e -> e));

    }

    /**
     * 转换Scores集合为ScoresVo集合
     * @param scores
     * @return
     */
    private static List<ScoresVo> toScoresList(List<Scores> scores) {
        if (scores == null) {
            return null;
        }
        return scores.stream().map(e->{
            ScoresVo scoresVo = toScoresVoForScores(e);
            return scoresVo;
        }).collect(Collectors.toList());
    }

    /**
     * 转换Scores为ScoresVo
     * @param bean
     * @return
     */
    public static ScoresVo toScoresVoForScores(Scores bean) {
        if (bean == null) {
            return null;
        }
        ScoresVo scoresVo = new ScoresVo();
        scoresVo.setScoresId(bean.getScoresId());
        scoresVo.setAnnuPrizeApplyId(bean.getAnnuPrizeApplyId());
        scoresVo.setSemester(bean.getSemester());
//        scoresVo.setLessonProgramNumber(bean.getLessonProgramNumber());
        scoresVo.setCourseName(bean.getCourseName());
        scoresVo.setScores(bean.getScores());
        scoresVo.setCredits(bean.getCredits());
        scoresVo.setGradeCategory(bean.getGradeCategory());
        scoresVo.setIsCreditCredits(bean.getIsCreditCredits());
        scoresVo.setCreateTime(bean.getCreateTime())
                .setCreateBy(bean.getCreateBy())
                .setUpdateTime(bean.getUpdateTime())
                .setUpdateBy(bean.getUpdateBy());
        return scoresVo;
    }

    /**
     * 转换AnnuPrizeApply为MajorRankVo
     * @param bean
     * @return
     */
    public static MajorRankVo toMajorRankVoForAnnuPrizeApply(AnnuPrizeApplyRank bean) {
        if (bean == null) {
            return null;
        }
        MajorRankVo majorRankVo = new MajorRankVo();
        majorRankVo.setAnnuPrizeApplyId(bean.getAnnuPrizeApplyId());
        majorRankVo.setAnnuPrizeId(bean.getAnnuPrizeId());
        majorRankVo.setStudnetUserId(bean.getStudnetUserId());
        majorRankVo.setCollegeClassId(bean.getCollegeClassId());
        majorRankVo.setMajorId(bean.getMajorId());
        majorRankVo.setEnglishLevelFour(bean.getEnglishLevelFour());
        majorRankVo.setIsUpdateGrade(bean.getIsUpdateGrade());
        majorRankVo.setUpdateRemark(bean.getUpdateRemark());
        majorRankVo.setMaterial(bean.getMaterial());
        majorRankVo.setLevelUrl(bean.getLevelUrl());
        majorRankVo.setStatus(bean.getStatus());
        majorRankVo.setMoralEducationPoints(bean.getMoralEducationPoints());
        majorRankVo.setIsFail(bean.getIsFail());
        majorRankVo.setDisciplinary(bean.getDisciplinary());
        majorRankVo.setPhysicalTestScores(bean.getPhysicalTestScores());
        majorRankVo.setCreditCredits(bean.getCreditCredits());
        majorRankVo.setTotalPoints(bean.getTotalPoints());
        majorRankVo.setAverageEnglishScore(bean.getAverageEnglishScore());
        majorRankVo.setCreditRank(bean.getCreditRank());
        majorRankVo.setRemark(bean.getRemark());
        majorRankVo.setCreateBy(bean.getCreateBy())
                .setCreateTime(bean.getCreateTime())
                .setUpdateBy(bean.getUpdateBy())
                .setUpdateTime(bean.getUpdateTime());
        return majorRankVo;
    }

    /**
     * 根据申请表查询对应成绩表,
     * @param list
     * @return Map<Long,List<Scores>> key:奖学金申请表id value:成绩表List集合
     */
    private Map<Long,List<Scores>> getScoreRanking(List<AnnuPrizeApplyRank> list) {
        //1.转申请表id
        List<Long> ids = list.stream().map(e -> e.getAnnuPrizeApplyId()).collect(Collectors.toList());
        if (CollUtil.isEmpty(ids)) {
            return null;
        }
        //2.根据申请表id查询成绩表
        List<Scores> scoresList = scoresMapper.selectList(
                new LambdaQueryWrapper<Scores>()
                        .in(Scores::getAnnuPrizeApplyId, ids)
        );
        //3.封装数据
        return scoresList.stream().collect(Collectors.groupingBy(Scores::getAnnuPrizeApplyId));
    }

    /**
     * 根据年度id和节点id获取奖学申请表
     * @param dto 查询条件
     * @param node 节点实体类 (节点类型范可能是 学院[C],年级[Y],专业[M]),前面校验限制死,只有这3种类型
     * @return List<AnnuPrizeApply>
     */
    private PageDTO<AnnuPrizeApplyRank> getApplyRanking( MajorRanDto dto ,CollegeClass node ) {
        //查询节点申请表集合
        List<Long> nodeIdList = new ArrayList<>();
        if(NodeType.fromCode(node.getType()) == NodeType.MAJOR){
            nodeIdList.add(node.getCollegeClassId());
        }else { //获取当前节点的子节点(专业集合)
            List<CollegeClass> children = this.findChildren(node.getCollegeClassId(), NodeType.MAJOR);
            CollUtil.addAll(nodeIdList, children.stream().map(e -> e.getCollegeClassId()).collect(Collectors.toList()));
        }
        //获取合格分数线
        Map<String, String> qualifiedScores = getScoreLine();
        //构建条件
        LambdaQueryWrapper<AnnuPrizeApplyRank> queryWrapper = new LambdaQueryWrapper<>();
//
//        List<AnnuPrizeApply> applyList = annuPrizeApplyMapper.selectList(
//                new LambdaQueryWrapper<AnnuPrizeApply>()
//                        .eq(AnnuPrizeApply::getMajorId, nodeId)//从专业节点查看搜索列表
//                        .eq(AnnuPrizeApply::getAnnuPrizeId, yearlyId)
//        );
        //必传参数 节点id集合 和 评奖年度id
        queryWrapper.in(AnnuPrizeApplyRank::getMajorId, nodeIdList)
                .eq(AnnuPrizeApplyRank::getAnnuPrizeId, dto.getYearlyId());
        //构造可以选参数和排序
        optionalParameters(dto, qualifiedScores, queryWrapper);
        // 分页查询
        Page<AnnuPrizeApplyRank> page = dto.toMpPage();
        annuPrizeApplyRankService.page(page, queryWrapper);
        return PageDTO.of(page,AnnuPrizeApplyRank.class);
    }

    /**
     * 构造可选参数和排序
     * @param dto 查询条件
     * @param qualifiedScores 获取合格分数线
     * @param queryWrapper 条件构造器
     */
    private static void optionalParameters(MajorRanDto dto, Map<String, String> qualifiedScores, LambdaQueryWrapper<AnnuPrizeApplyRank> queryWrapper) {
        // 英语四级合格
        if (dto.getEnglishQualified() != null) {
            String score = qualifiedScores.get("english_level_four");
            String condition = dto.getEnglishQualified() ?
                    "CAST(english_level_four AS SIGNED) >= {0}" :
                    "CAST(english_level_four AS SIGNED) < {0}";
            queryWrapper.apply(condition, score);
        }

        // 平均英语成绩合格
        if (dto.getEnglishAverageQualified() != null) {
            String score = qualifiedScores.get("average_english_score");
            String condition = dto.getEnglishAverageQualified() ?
                    "CAST(average_english_score AS SIGNED) >= {0}" :
                    "CAST(average_english_score AS SIGNED) < {0}";
            queryWrapper.apply(condition, score);
        }

        // 德育分合格
        if (dto.getMoralQualified() != null) {
            String score = qualifiedScores.get("moral_education_points");
            String condition = dto.getMoralQualified() ?
                    "CAST(moral_education_points AS SIGNED) >= {0}" :
                    "CAST(moral_education_points AS SIGNED) < {0}";
            queryWrapper.apply(condition, score);
        }

        // 是否挂科
        if (dto.getFail() != null) {
            queryWrapper.eq(AnnuPrizeApplyRank::getIsFail, dto.getFail() ? "Y" : "N");
        }

        // 是否违纪
        if (dto.getIsDisciplinary() != null) {
            queryWrapper.eq(AnnuPrizeApplyRank::getIsDisciplinary, dto.getIsDisciplinary() ? "Y" : "N");
        }

        // 学生手册分数合格
        if (dto.getTotalPoints() != null) {
            String score = qualifiedScores.get("total_points");
            String condition = dto.getTotalPoints() ?
                    "CAST(total_points AS SIGNED) >= {0}" :
                    "CAST(total_points AS SIGNED) < {0}";
            queryWrapper.apply(condition, score);
        }

        // 体测成绩合格
        if (dto.getPhysicalMeasurements() != null) {
            String score = qualifiedScores.get("physical_test_scores");
            String condition = dto.getPhysicalMeasurements() ?
                    "CAST(physical_test_scores AS SIGNED) >= {0}" :
                    "CAST(physical_test_scores AS SIGNED) < {0}";
            queryWrapper.apply(condition, score);
        }

        // 状态筛选
        if (StringUtils.isNotBlank(dto.getStatus())) {
            queryWrapper.eq(AnnuPrizeApplyRank::getStatus, dto.getStatus());
        }
        // 申请修改成绩 isUpdateGrade
        if (StringUtils.isNotBlank(dto.getIsUpdateGrade())) {
            queryWrapper.eq(AnnuPrizeApplyRank::getIsUpdateGrade, dto.getIsUpdateGrade());
        }


        //排序,需求要求,不安装创建时间排序
        queryWrapper
                // 1. 按 major_id 升序
                .last("ORDER BY major_id ASC, annu_prize_id ASC, (credit_rank IS NULL) ASC, credit_rank ASC");

    }

    /**
     * 获取对应成绩合格线
     * @return
     */
    public Map<String,String> getScoreLine(){
        //todo 从nacos获取
        // 从配置获取合格分数线，示例中用静态Map代替
        Map<String, String> qualifiedScores = new HashMap<>();
        qualifiedScores.put("english_level_four", "355");       // 英语四级合格线
        qualifiedScores.put("average_english_score", "70");     // 平均英语合格线
        qualifiedScores.put("moral_education_points", "85");    // 德育分合格线
        qualifiedScores.put("physical_test_scores", "60");      // 体测合格线
        qualifiedScores.put("total_points", "90");              // 学生手册合格线
        return qualifiedScores;
    }


    /**
     * 校验年度和节点
     * @param nodeId 节点id
     * @param yearlyId 年度id
     * @return 查询节点
     */
    private CollegeClass checkNodeIdAndYearlyId(Long nodeId, Long yearlyId) {
        //节点类型校验
        CollegeClass node = this.getById(nodeId);
        if (node == null) {
            throw new ServiceException("节点不存在");
        }
        NodeType type = NodeType.fromCode(node.getType());
        if (type == NodeType.CLASS ){
            throw new ServiceException("查询节点类型错误,当前节点类型无法查询");
        }

        if (type != NodeType.MAJOR && !isNodeBelongsToCollegeUser(nodeId) ){ //不是专业节点,就使用专门学院人员的判断
            throw new ServiceException("你没有当前节点权限,无法查看");
        }else if(!this.isNodeBelongsToUser(nodeId)){ //专业节点,通用节点权限判断就可以实现
            throw new ServiceException("你没有当前节点权限,无法查看");
        }

        AnnuPrize annuPrize = annuPrizeService.getById(yearlyId);
        if (annuPrize == null) {
            throw new ServiceException("年份不存在");
        }

        return node;
    }

    /**
     * 设置用户信息
     * @param collegeClass
     * @param teacherPages
     * @param studentPages
     */
    private void setUserInfo(CollegeClass collegeClass, Page<SysUserVo> teacherPages, Page<SysUserVo> studentPages) {
        // 设置班级名称
        teacherPages.getRecords().forEach(t -> t.setClassName(collegeClass.getCollegeName()));
        studentPages.getRecords().forEach(s -> s.setClassName(collegeClass.getCollegeName()));
        // 设置学院名称
//        dictDataService.lambdaQuery().eq(DictData::getDictType, DictTypeConstant.COLLEGE)
//                .eq(DictData::getDictValue, collegeClass.getCollegeVlaue())
//                .oneOpt()//操作: 查询一个
//                .ifPresent(d -> {
//                    teacherPages.getRecords().forEach(t -> t.setCollegeName(d.getDictLabel()));
//                    studentPages.getRecords().forEach(s -> s.setCollegeName(d.getDictLabel()));
//                });
        // 设置用户状态
        teacherPages.getRecords().forEach(t -> t.setStatusName(UserStatus.getInfoByCode(t.getStatus())));
        studentPages.getRecords().forEach(s -> s.setStatusName(UserStatus.getInfoByCode(s.getStatus())));
    }

    /**
     * 检查不存在的学生userId
     * @param collegeClassId
     * @param userIds
     */
    private void checkNotExistStudentIds(Long collegeClassId, List<Long> userIds) {
        LambdaQueryWrapper<StudentClass> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StudentClass::getCollegeClassId, collegeClassId)
                .in(StudentClass::getUserId, userIds);
        List<StudentClass> list = studentClassService.list(wrapper);
        Set<Long> existUserIds = list.stream().map(StudentClass::getUserId).collect(Collectors.toSet());
        List<Long> notExistUserIds = new ArrayList<>();
        for (Long userId : userIds) {
            if (!existUserIds.contains(userId)) {
                notExistUserIds.add(userId);
            }
        }
        if (CollUtil.isNotEmpty(notExistUserIds)) {
            throw new ServiceException("以下学生id不存在，无法删除：" + StrUtil.join("，", notExistUserIds), 400);
        }
    }

    /**
     * 检查不存在的老师userId
     * @param collegeClassId
     * @param userIds
     */
    private void checkNotExistTeacherIds(Long collegeClassId, List<Long> userIds) {
        LambdaQueryWrapper<TeacherClass> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TeacherClass::getCollegeClassId, collegeClassId)
                .in(TeacherClass::getUserId, userIds);
        List<TeacherClass> list = teacherClassService.list(wrapper);
        Set<Long> existUserIds = list.stream().map(TeacherClass::getUserId).collect(Collectors.toSet());
        List<Long> notExistUserIds = new ArrayList<>();
        for (Long userId : userIds) {
            if (!existUserIds.contains(userId)) {
                notExistUserIds.add(userId);
            }
        }
        if (CollUtil.isNotEmpty(notExistUserIds)) {
            throw new ServiceException("以下老师id不存在，无法删除：" + StrUtil.join("，", notExistUserIds), 400);
        }
    }

    /**
     * 保存学生班级，老师班级对照数据
     *
     * @param tsDtos
     * @param collegeNameMap
     * @param userNameMap
     */
    private String saveStudentTeacherClass(List<TeacherStudentDto> tsDtos, Map<String, Long> collegeNameMap, Map<String, Long> userNameMap) {
        // 构建对象集合
        List<StudentClass> studentClasses = new ArrayList<>();
        List<TeacherClass> teacherClasses = new ArrayList<>();
        for (TeacherStudentDto tsDto : tsDtos) {
            if (StrUtil.isNotBlank(tsDto.getStudentUserName())) {
                studentClasses.add(new StudentClass()
                        .setCollegeClassId(collegeNameMap.get(tsDto.getCollegeName()))
                        .setUserId(userNameMap.get(tsDto.getStudentUserName())));
            }
            if (StrUtil.isNotBlank(tsDto.getTeacherUserName())) {
                teacherClasses.add(new TeacherClass()
                        .setCollegeClassId(collegeNameMap.get(tsDto.getCollegeName()))
                        .setUserId(userNameMap.get(tsDto.getTeacherUserName())));
            }
        }

        // 查询是否有已经存在的学生-班级对照数据
        LambdaQueryWrapper<StudentClass> scWrapper = new LambdaQueryWrapper<>();
        for (StudentClass studentClass : studentClasses) {
            scWrapper.or(w -> w.eq(StudentClass::getUserId, studentClass.getUserId())
                    .eq(StudentClass::getCollegeClassId, studentClass.getCollegeClassId()));
        }
        List<StudentClass> existStudents = studentClassService.list(scWrapper);
        // 查询是否有已经存在的老师-班级对照数据
        LambdaQueryWrapper<TeacherClass> tcWrapper = new LambdaQueryWrapper<>();
        for (TeacherClass teacherClass : teacherClasses) {
            tcWrapper.or(w -> w.eq(TeacherClass::getUserId, teacherClass.getUserId())
                    .eq(TeacherClass::getCollegeClassId, teacherClass.getCollegeClassId()));
        }
        List<TeacherClass> existTeachers = teacherClassService.list(tcWrapper);

        // 只保存还没有保存过的数据
        List<StudentClass> toSaveStudents = studentClasses.stream()
                .filter(sc -> !CollUtil.contains(existStudents, sc)).collect(Collectors.toList());
        studentClassService.saveBatch(toSaveStudents);
        List<TeacherClass> toSaveTeachers = teacherClasses.stream()
                .filter(tc -> !CollUtil.contains(existTeachers, tc)).collect(Collectors.toList());
        teacherClassService.saveBatch(toSaveTeachers);

        // 构建重复数据的返回消息，已保存过的数据要返回提示信息
        return buildDuplicateMessage(tsDtos, existStudents, existTeachers, collegeNameMap, userNameMap);
    }

    /**
     * 构建重复数据的返回消息
     * @return
     * @param tsDtos
     * @param existStudents
     * @param existTeachers
     * @param collegeNameMap
     * @param userNameMap
     */
    private String buildDuplicateMessage(List<TeacherStudentDto> tsDtos, List<StudentClass> existStudents,
            List<TeacherClass> existTeachers, Map<String, Long> collegeNameMap, Map<String, Long> userNameMap) {
        List<String> messages = new ArrayList<>();
        for (int i = 0; i < tsDtos.size(); i++) {
            List<String> rowMsgs = new ArrayList<>();
            TeacherStudentDto dto = tsDtos.get(i);
            if (CollUtil.contains(existStudents, new StudentClass()
                    .setCollegeClassId(collegeNameMap.get(dto.getCollegeName()))
                    .setUserId(userNameMap.get(dto.getStudentUserName())))) {
                rowMsgs.add("学生");
            }
            if (CollUtil.contains(existTeachers, new TeacherClass()
                    .setCollegeClassId(collegeNameMap.get(dto.getCollegeName()))
                    .setUserId(userNameMap.get(dto.getTeacherUserName())))) {
                rowMsgs.add("老师");
            }
            if (CollUtil.isNotEmpty(rowMsgs)) {
                messages.add("第" + (i + 2) + "行" + StrUtil.join("、", rowMsgs));
            }
        }
        return CollUtil.isEmpty(messages) ? "" : "存在重复数据，已忽略：" + StrUtil.join("，", messages);
    }

    /**
     * 查询学生列表
     *
     * @param collegeClassId
     * @param studentUserName
     * @param studentNickName
     * @param studentPageNum
     * @param studentPageSize
     * @return
     */
    private Page<SysUserVo> selectStudentVos(Long collegeClassId, String studentUserName, String studentNickName,
                                             Integer studentPageNum, Integer studentPageSize) {
        Set<Long> studentUserIds = studentClassService.lambdaQuery().eq(StudentClass::getCollegeClassId, collegeClassId)
                .list().stream().map(StudentClass::getUserId).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(studentUserIds)) {
            Page<SysUser> page = new Page<>(studentPageNum, studentPageSize);
            sysUserService.lambdaQuery().in(SysUser::getUserId, studentUserIds)
                    .like(StrUtil.isNotBlank(studentUserName), SysUser::getUserName, studentUserName)
                    .like(StrUtil.isNotBlank(studentNickName), SysUser::getNickName, studentNickName)
                    .orderByDesc(SysUser::getUserName).page(page);
            List<SysUserVo> sysUserVos = BeanCopyUtils.copyBeans(page.getRecords(), SysUserVo.class);
            Page<SysUserVo> userPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
            userPage.setRecords(new ArrayList<>()).getRecords().addAll(sysUserVos);
            return userPage;
        } else {
            return new Page<>();
        }
    }

    /**
     * 查询老师列表
     *
     * @param collegeClassId
     * @param teacherUserName
     * @param teacherNickName
     * @param teacherPageNum
     * @param teacherPageSize
     * @return
     */
    private Page<SysUserVo> selectTeacherVos(Long collegeClassId, String teacherUserName, String teacherNickName,
                                             Integer teacherPageNum, Integer teacherPageSize) {
        Set<Long> teacherUserIds = teacherClassService.lambdaQuery().eq(TeacherClass::getCollegeClassId, collegeClassId)
                .list().stream().map(TeacherClass::getUserId).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(teacherUserIds)) {
            Page<SysUser> page = new Page<>(teacherPageNum, teacherPageSize);
            sysUserService.lambdaQuery().in(SysUser::getUserId, teacherUserIds)
                   .like(StrUtil.isNotBlank(teacherUserName), SysUser::getUserName, teacherUserName)
                   .like(StrUtil.isNotBlank(teacherNickName), SysUser::getNickName, teacherNickName)
                   .orderByDesc(SysUser::getUserName).page(page);
            List<SysUserVo> sysUserVos = BeanCopyUtils.copyBeans(page.getRecords(), SysUserVo.class);
            Page<SysUserVo> userPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
            userPage.setRecords(new ArrayList<>()).getRecords().addAll(sysUserVos);
            return userPage;
        } else {
            return new Page<>();
        }
    }

    /**
     * 校验每一行数据是否有字段缺失
     * @param tsDtos
     */
    private void checkEachRowFieldMissing(List<TeacherStudentDto> tsDtos) {
        List<String> missingMsgs = new ArrayList<>();
        for (int i = 0; i < tsDtos.size(); i++) {
            // 先收集单行内确实字段的信息
            List<String> rowMsgs = new ArrayList<>();
            TeacherStudentDto dto = tsDtos.get(i);
            if (StrUtil.isBlank(dto.getCollegeName())) {
                rowMsgs.add("班级名称");
            }
            if (StrUtil.isBlank(dto.getStudentUserName()) && StrUtil.isBlank(dto.getTeacherUserName())) {
                rowMsgs.add("学生账号（学号）和老师账号（工号）");
            }
            if (CollUtil.isNotEmpty(rowMsgs)) {
                // 由于excel第一行是标题，且循环计数从0开始，所以对应excel的行号应该是i+2
                missingMsgs.add("第" + (i + 2) + "行的" + StrUtil.join("、", rowMsgs));
            }
        }
        if (CollUtil.isNotEmpty(missingMsgs)) {
            // 最后拼接所有行缺失字段信息
            throw new ServiceException("Excel缺失了一些字段：" + StrUtil.join("，", missingMsgs), 400);
        }
    }

    /**
     * 校验学生只能绑定一个班级
     * @param collegeNameMap
     * @param userNameMap userName-userId
     * @param tsDtos
     */
    private void checkStudentInOneClass(Map<String, Long> collegeNameMap, Map<String, Long> userNameMap, List<TeacherStudentDto> tsDtos) {
        // 校验文件中的学生只能在一个班级里
        List<String> msg = new ArrayList<>();
        Set<String> dupStudent = new HashSet<>();
        for (int i = 0; i < tsDtos.size(); i++) {
            TeacherStudentDto dto = tsDtos.get(i);
            if (dupStudent.contains(dto.getStudentUserName())) {
                msg.add("第" + (i + 2) + "行学生(" + dto.getStudentUserName() + ")");
            }
            dupStudent.add(dto.getStudentUserName());
        }
        if (CollUtil.isNotEmpty(msg)) {
            throw new ServiceException("excel中学生不允许绑定多个班级：" + StrUtil.join(",", msg), 400);
        }

        // 校验学生是否在数据库中已绑定了其他班级
        LambdaQueryWrapper<StudentClass> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(StudentClass::getUserId, tsDtos.stream().map(t -> userNameMap.get(t.getStudentUserName())).collect(Collectors.toSet()));
        List<StudentClass> studentClasses = studentClassService.list(wrapper);
        for (int i = 0; i < tsDtos.size(); i++) {
            TeacherStudentDto dto = tsDtos.get(i);
            for (StudentClass existData : studentClasses) {
                // 同一个userId，不同的collegeClassId，就表示绑定过其他班级了
                if (existData.getUserId().equals(userNameMap.get(dto.getStudentUserName()))
                        && !existData.getCollegeClassId().equals(collegeNameMap.get(dto.getCollegeName()))) {
                    msg.add("第" + (i + 2) + "行学生(" + dto.getStudentUserName() + ")");
                    break;
                }
            }
        }
        if (CollUtil.isNotEmpty(msg)) {
            throw new ServiceException("以下学生已绑定过其他班级，不允许重复绑定：" + StrUtil.join(",", msg), 400);
        }
    }

    /**
     * 校验数据是否重复
     * @param tsDtos
     */
    private void checkDuplicate(List<TeacherStudentDto> tsDtos) {
        // excel文件中的班级-老师-学生关系不能重复
        List<String> msgkeys = new ArrayList<>();
        Set<String> dupKeys = new HashSet<>();
        for (int i = 0; i < tsDtos.size(); i++) {
            TeacherStudentDto dto = tsDtos.get(i);
            String dupKey = StrUtil.join("-", dto.getCollegeName(), dto.getTeacherUserName(), dto.getStudentUserName());
            if (dupKeys.contains(dupKey)) {
                msgkeys.add("第" + (i + 2) + "行");
            }
            dupKeys.add(dupKey);
        }
        if (CollUtil.isNotEmpty(msgkeys)) {
            throw new ServiceException("excel文件中存在重复的班级-老师-学生关系数据：" + StrUtil.join("，", msgkeys), 400);
        }
    }

    /**
     * 校验学生、老师是否有对应的权限
     * @param sysUsers
     * @param tsDtos
     */
    private void checkStudentTeacherRole(List<SysUser> sysUsers, List<TeacherStudentDto> tsDtos) {
        Map<Long, Set<String>> userRoleKeyMap = this.selectUserRoleKeys(sysUsers.stream()
                .map(SysUser::getUserId).collect(Collectors.toSet()));
        Map<String, SysUser> userNameMap = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserName, Function.identity()));

        // 逐行校验excel的学生和老师是否有对应的权限
        List<String> noRoleMsgs = new ArrayList<>();
        for (int i = 0; i < tsDtos.size(); i++) {
            TeacherStudentDto dto = tsDtos.get(i);
            if (StrUtil.isNotBlank(dto.getStudentUserName())) {
                SysUser student = userNameMap.get(dto.getStudentUserName());
                if (userRoleKeyMap.get(student.getUserId()) == null
                        || !userRoleKeyMap.get(student.getUserId()).contains(SysRoleEnum.STUDENT.getRoleKey())) {
                    noRoleMsgs.add("第" + (i + 2) + "行的学生(" + dto.getStudentUserName() + ")没有学生权限");
                }
            }
            if (StrUtil.isNotBlank(dto.getTeacherUserName())) {
                SysUser teacher = userNameMap.get(dto.getTeacherUserName());
                if (userRoleKeyMap.get(teacher.getUserId()) == null
                        || !userRoleKeyMap.get(teacher.getUserId()).contains(SysRoleEnum.TEACHER.getRoleKey())) {
                    noRoleMsgs.add("第" + (i + 2) + "行的老师(" + dto.getTeacherUserName() + ")没有老师权限");
                }
            }
        }
        // 没有权限的信息拼接报错
        if (CollUtil.isNotEmpty(noRoleMsgs)) {
            throw new ServiceException("上传的人员无对应权限：" + StrUtil.join("，", noRoleMsgs), 400);
        }
    }

    /**
     * 查询学生老师user数据
     * @param tsDtos
     * @return
     */
    private List<SysUser> selectStuTeaUsers(List<TeacherStudentDto> tsDtos) {
        Set<String> stuUserNames = tsDtos.stream().map(TeacherStudentDto::getStudentUserName).filter(StrUtil::isNotBlank).collect(Collectors.toSet());
        Set<String> teaUserNames = tsDtos.stream().map(TeacherStudentDto::getTeacherUserName).filter(StrUtil::isNotBlank).collect(Collectors.toSet());
        Set<String> allUserNames = new HashSet<>();
        CollUtil.addAll(allUserNames, stuUserNames);
        CollUtil.addAll(allUserNames, teaUserNames);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(SysUser::getUserName, allUserNames);
        List<SysUser> sysUsers = sysUserService.list(wrapper);
        if (CollUtil.isEmpty(sysUsers)) {
            throw new ServiceException("用户数据为空", 400);
        }
        Set<String> userNames = sysUsers.stream().map(SysUser::getUserName).collect(Collectors.toSet());
        Map<String, String> userNickNameMap = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserName, SysUser::getNickName));

        if (CollUtil.isNotEmpty(stuUserNames)) {
            // 校验学生学号是否存在
            Set<String> notExistStuUserNames = new HashSet<>();
            for (String stuUserName : stuUserNames) {
                if (!CollUtil.contains(userNames, stuUserName)) {
                    notExistStuUserNames.add(stuUserName);
                }
            }
            if (CollUtil.isNotEmpty(notExistStuUserNames)) {
                throw new ServiceException("以下学生学号不存在：" + StrUtil.join("，", notExistStuUserNames), 400);
            }
            // 校验学生姓名是否正确
            Set<String> wrongStuUserNames = new HashSet<>();
            for (TeacherStudentDto tsDto : tsDtos) {
                if (!StrUtil.equals(tsDto.getStudentNickName(), userNickNameMap.get(tsDto.getStudentUserName()))) {
                    wrongStuUserNames.add(tsDto.getStudentUserName());
                }
            }
            if (CollUtil.isNotEmpty(wrongStuUserNames)) {
                throw new ServiceException("学生姓名填写错误，学号：" + StrUtil.join("，", wrongStuUserNames), 400);
            }
        }

        if (CollUtil.isNotEmpty(teaUserNames)) {
            // 校验老师工号是否存在
            Set<String> notExistTesUserNames = new HashSet<>();
            for (String teaUserName : teaUserNames) {
                if (!CollUtil.contains(userNames, teaUserName)) {
                    notExistTesUserNames.add(teaUserName);
                }
            }
            if (CollUtil.isNotEmpty(notExistTesUserNames)) {
                throw new ServiceException("以下老师工号不存在：" + StrUtil.join("，", notExistTesUserNames), 400);
            }
            // 校验老师姓名是否正确
            Set<String> wrongTesUserNames = new HashSet<>();
            for (TeacherStudentDto tsDto : tsDtos) {
                if (!StrUtil.equals(tsDto.getTeacherNickName(), userNickNameMap.get(tsDto.getTeacherUserName()))) {
                    wrongTesUserNames.add(tsDto.getTeacherUserName());
                }
            }
            if (CollUtil.isNotEmpty(wrongTesUserNames)) {
                throw new ServiceException("老师姓名填写错误，工号：" + StrUtil.join("，", wrongTesUserNames), 400);
            }
        }
        return sysUsers;
    }

    /**
     * 查询班级,
     * @param teacherStudentDtos
     * @return 返回班级列表(会过滤只有班级类型)
     */
    private List<CollegeClass> selectCollegeClasses(List<TeacherStudentDto> teacherStudentDtos) {
        Set<String> inputCollegeNames = teacherStudentDtos.stream().map(TeacherStudentDto::getCollegeName).collect(Collectors.toSet());
        LambdaQueryWrapper<CollegeClass> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(CollegeClass::getCollegeName, inputCollegeNames)
                .eq(CollegeClass::getType, ClassConstant.TYPE_G); //查询类型只能是班级
        List<CollegeClass> collegeClasses = this.list(wrapper);
        // 校验班级是否存在
        List<String> notExistNames = new ArrayList<>();
        Set<String> dbCollegeNames = collegeClasses.stream()
                .map(CollegeClass::getCollegeName)//转为班级名字
                .collect(Collectors.toSet());
        for (String inputName : inputCollegeNames) {
            if (!dbCollegeNames.contains(inputName)) {
                notExistNames.add(inputName);
            }
        }
        if (CollUtil.isNotEmpty(notExistNames)) {
            throw new ServiceException("以下班级不存在：" + StrUtil.join("，", notExistNames), 400);
        }


        return collegeClasses;
    }

    /**
     * 判断当前用户是否有角色
     * @param sysRoleEnums 角色枚举
     * @return true(有)/false(无)
     */
    @Override
    public boolean hasRole(SysRoleEnum... sysRoleEnums) {
        LambdaQueryWrapper<SysUserRole> userRoleWrapper = new LambdaQueryWrapper<>();
        userRoleWrapper.eq(SysUserRole::getUserId, SecurityUtils.getUserId());
        List<SysUserRole> sysUserRoles = sysUserRoleService.list(userRoleWrapper);
        if (CollUtil.isNotEmpty(sysUserRoles)) {
            Set<Long> roleIds = sysUserRoles.stream().map(SysUserRole::getRoleId).collect(Collectors.toSet());
            LambdaQueryWrapper<SysRole> roleWrapper = new LambdaQueryWrapper<>();
            roleWrapper.in(SysRole::getRoleId, roleIds)
                    .in(SysRole::getRoleKey, Arrays.stream(sysRoleEnums).map(SysRoleEnum::getRoleKey).collect(Collectors.toSet()));
            List<SysRole> sysRoles = sysRoleService.list(roleWrapper);
            return CollUtil.isNotEmpty(sysRoles);
        }
        return false;
    }

    /**
     * 查询用户角色键
     * @param userIds 用户id集合
     * @return 用户角色键集合
     */
    private Map<Long, Set<String>> selectUserRoleKeys(Set<Long> userIds) {
        Map<Long, Set<String>> userRoleKeyMap = new HashMap<>();
        LambdaQueryWrapper<SysUserRole> userRoleWrapper = new LambdaQueryWrapper<>();
        userRoleWrapper.in(SysUserRole::getUserId, userIds);
        List<SysUserRole> sysUserRoles = sysUserRoleService.list(userRoleWrapper);
        if (CollUtil.isNotEmpty(sysUserRoles)) {
            Set<Long> roleIds = sysUserRoles.stream().map(SysUserRole::getRoleId).collect(Collectors.toSet());
            List<SysRole> sysRoles = sysRoleService.listByIds(roleIds);
            if (CollUtil.isNotEmpty(sysRoles)) {
                for (SysUserRole sysUserRole : sysUserRoles) {
                    sysRoles.stream()
                            .filter(r -> sysUserRole.getRoleId().equals(r.getRoleId()))
                            .map(SysRole::getRoleKey)
                            .findFirst()
                            .ifPresent(roleKey -> {
                                Set<String> roleKeys = userRoleKeyMap.computeIfAbsent(sysUserRole.getUserId(), k -> new HashSet<>());
                                roleKeys.add(roleKey);
                            });
                }
            }
        }
        return userRoleKeyMap;
    }


    @Override
    @Transactional
    public boolean updateNodeYearlyNumber(UpdateNodeYearlyNumber request) {
        //1.判断节点是否存在并且只能是同级 专业节点
        AnnuHeadCount headCount = annuHeadCountService.getById(request.getAnnuHeadCountId());
        if(headCount == null ){
            throw new ServiceException("节点不存在");
        } else if (NodeType.fromCode(headCount.getCountType()) != NodeType.MAJOR) {
            throw new ServiceException("节点类型错误,只能修改专业节点的获奖总人数(人工设定名额)");
        }
        //3.再判断有没有当前节点权限(需 学院\管理员 权限)
        if(!this.isNodeBelongsToCollegeUser(headCount.getCollegeClassId())){
            throw new ServiceException("没有当前节点权限");
        }
        //4
        headCount.setWinningTotal(String.valueOf(request.getWinningTotal()));
        return annuHeadCountService.updateById(headCount);
    }

    // 静态字段（评奖信息导出用）
    private static final LinkedHashMap<String, String> EXPORT_FIELDS = new LinkedHashMap<String, String>() {{
        put("creditRank", "排名");
        put("studnetUserId", "学号");
        put("nickName", "姓名");
        put("creditCredits", "学分绩");
        put("englishLevelFour", "四级");
        put("averageEnglishScore", "平均英语成绩");
        put("physicalTestScores", "体测");
        put("totalPoints", "学生手册");
        put("moralEducationPoints", "德育分");
        put("awardLevel", "获奖等级");
    }};

    @Override
    public void exportPrizeRanking(HttpServletResponse response, MajorRanDto dto) {
        try {
            // 参数校验
            validateParams(dto);

            // 获取全量数据
            List<AnnuPrizeApplyRank> data = fetchFullData(dto);

            // 配置响应头
            prepareResponse(response ,dto);

            // 执行导出
            ExcelExportUtils.export(
                    data,
                    EXPORT_FIELDS,
                    "scoresList",
                    response.getOutputStream()
            );
        } catch (Exception e) {
            throw new ServiceException("导出失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public boolean deleteInstitute(Long userId, Long collegeClassId) {
        //基础校验(不为空)
        if (userId == null) {
            throw new ServiceException("用户ID不能为空" , 400);
        }
        if (collegeClassId == null) {
            throw new ServiceException("学院ID不能为空" ,  400);
        }

        //权限校验(仅管理员可操作)
        if (!hasRole(SysRoleEnum.ADMIN)) {
            throw new ServiceException("仅管理员拥有权限操作" , 400);
        }

        //判断当前绑定关系是否存在
        InstituteClass instituteClass = instituteClassService.getOne(new LambdaQueryWrapper<InstituteClass>()
                .eq(InstituteClass::getUserId, userId)
                .eq(InstituteClass::getCollegeClassId, collegeClassId));

        //删除绑定关系
        if (instituteClass != null) {
            //DELETE FROM t_institute_class WHERE user_id=? AND college_class_id=?
            return instituteClassService.remove(new LambdaQueryWrapper<InstituteClass>()
                    .eq(InstituteClass::getUserId, userId)
                    .eq(InstituteClass::getCollegeClassId, collegeClassId));
        }else{
            throw new ServiceException("当前绑定关系不存在", 400);
        }

    }

    private void validateParams(MajorRanDto dto) {

        // 检查当前评奖年度和节点是否为空
        if (dto.getYearlyId() == null){
            throw new ServiceException("年度不能为空");
        }
        if (dto.getNodeId() == null) {
            throw new ServiceException("节点不能为空");
        }

        // 检查当前评奖年度是否存在
        AnnuPrize annuPrize = annuPrizeService.getById(dto.getYearlyId());
        if (annuPrize == null || annuPrize.getDelFlag().equals("1")) {
            throw new ServiceException("当前评奖年度不存在或已删除");
        }

        // 检查节点是否存在
        CollegeClass node = this.getById(dto.getNodeId());
        if (node == null) {
            throw new ServiceException("欲导出的节点不存在");
        }

        //检查节点类型是否为专业
        if (NodeType.fromCode(node.getType()) != NodeType.MAJOR) {
            throw new ServiceException("节点类型错误,只能导出专业节点的评奖汇总信息");
        }
    }

    private List<AnnuPrizeApplyRank> fetchFullData(MajorRanDto dto) {
        //获取全量信息
        dto.setPageNo(1L);
        dto.setPageSize(Long.MAX_VALUE);

        //复用接口,查询该年度该节点评奖汇总信息
        List<String> messages = new ArrayList<>();
        List<AnnuPrizeApplyRank> list = this.getMajorRanking(dto).getList();

        //逐个校验，检查该同学的该年度成绩记录列表是否为空
        for(AnnuPrizeApplyRank rank : list){
            if(rank.getScoresList() == null){
                messages.add(String.format("学号为[%s]的[%s]的同学，该年度成绩记录列表为空!", rank.getUserName(), rank.getNickName()));
            }
        }
        if (!messages.isEmpty()) {
            throw new ServiceException("查询失败：\n" + String.join("\n", messages));
        }else {
            return list;
        }
    }

    private void prepareResponse(HttpServletResponse response , MajorRanDto dto ) throws IOException {
        // 获取专业信息
        CollegeClass node = baseMapper.selectById(dto.getNodeId());
        if (node == null) {
            throw new RuntimeException("专业节点信息不存在，ID：" + dto.getNodeId());
        }

        // 获取年级信息
        Long majorParentId = node.getParentId();
        CollegeClass gradeNode = baseMapper.selectById(majorParentId);
        if (gradeNode == null) {
            throw new RuntimeException("父级年级信息不存在，ID：" + majorParentId);
        }

        // 获取学院信息
        Long gradeNodeParentId = gradeNode.getParentId();
        CollegeClass collegeNode = baseMapper.selectById(gradeNodeParentId);
        if (collegeNode == null) {
            throw new RuntimeException("父级学院信息不存在，ID：" + gradeNodeParentId);
        }

        // 获取年度信息
        AnnuPrize yearly = annuPrizeService.getById(dto.getYearlyId());
        if (yearly == null) {
            throw new RuntimeException("年度信息不存在，ID：" + dto.getYearlyId());
        }

        //拼接文件名
        String fileName = new StringBuilder()
                .append(collegeNode.getCollegeName())
                .append("-")
                .append(gradeNode.getCollegeName())
                .append("-")
                .append(node.getCollegeName())
                .append("-")
                .append(yearly.getAnnuPrizeName())
                .append("评奖汇总信息.xlsx")
                .toString();

        //设置响应头
        String encodedFileName = URLEncoder.encode(fileName, "UTF-8");
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + encodedFileName + "\"");
    }

}

