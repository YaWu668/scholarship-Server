package com.xk.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.lang.Assert;
import cn.hutool.core.util.StrUtil;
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
import com.xk.pojo.dto.NodeCreateRequest;
import com.xk.pojo.dto.NodeUpdateRequest;
import com.xk.pojo.vo.MajorRankVo;
import com.xk.pojo.vo.ScoresVo;
import com.xk.pojo.vo.YearlyNumberVo;
import com.xk.service.*;
import com.xk.utils.BeanCopyUtils;
import com.xk.utils.MyTreeUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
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
    private final AnnuPrizeApplyMapper annuPrizeApplyMapper;
    /**
     * 成绩表
     */
    private final ScoresMapper scoresMapper;
    @Transactional
    @Override
    public int deleteNode(Long nodeId) {
        // 1. 检查节点是否存在
        CollegeClass node = this.getById(nodeId);
        if (node == null) {
            throw new IllegalArgumentException("节点不存在");
        }

        // 2. 检查是否存在子节点
        if (baseMapper.countChildrenByParentId(nodeId) > 0) {
            throw new IllegalStateException("存在子节点，无法删除");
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
            throw new IllegalStateException("存在人员绑定，无法删除");
        }

        // 3. 执行删除
        int i = baseMapper.deleteById(nodeId);
        if (i == 0) {
            throw new ServiceException("删除失败");
        }
        return i;
    }

    @Override
    public void checkStudentTeacherRole(List<Long> studentIds) {
        //参数校验
        if (CollUtil.isEmpty(studentIds)) {
            throw new ServiceException("参数不能为空");
        }
        List<String> erroeMessages = new ArrayList<>();
        Long userId = SecurityUtils.getUserId();//当前用户id
        //1.校验学生id是否存在
        HashSet<Long> idSet = new HashSet<>(studentIds);//去重
        List<SysUser> studentUser = sysUserService.listByIds(idSet);
        studentUser.forEach(student -> {
            if(!idSet.contains(student.getUserId())){
                erroeMessages.add("用户id为" + student.getUserId() + "的用户不存在");
            }
        });
        if (CollUtil.isNotEmpty(erroeMessages)) {
            throw new ServiceException(StrUtil.join("\n", erroeMessages));
        }
        //2.学生是否为老师的学生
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
    public void checkStudentBingding(List<Long> studentIds) {
        //参数校验
        if (CollUtil.isEmpty(studentIds)) {
            throw new ServiceException("参数不能为空");
        }
        List<String> erroeMessages = new ArrayList<>();
        Long userId = SecurityUtils.getUserId();//当前用户id
        //1.校验学生id是否存在
        HashSet<Long> idSet = new HashSet<>(studentIds);//去重
        List<SysUser> studentUser = sysUserService.listByIds(idSet);
        studentUser.forEach(student -> {
            if(!idSet.contains(student.getUserId())){
                erroeMessages.add("用户id为" + student.getUserId() + "的用户不存在");
            }
        });
        if (CollUtil.isNotEmpty(erroeMessages)) {
            throw new ServiceException(StrUtil.join("\n", erroeMessages));
        }
        //2.学生是否为学院人员下面的学生
        List<Long> myStudentIdList = baseMapper.getStudentIdsByInstituteIdAndStudentIds(userId, idSet);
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
//        checkUserRole(list,);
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
        queryWrapper.apply("NOT EXISTS (SELECT 1 FROM sys_user_role WHERE user_id = sys_user.user_id AND role_id = {0})", roleId);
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
        //todo 权限校验,判断当前id属不属于用户自己,实现方法,获取用户全部节点,进行判断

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
    public YearlyNumberVo selecyYearlyNumberByNodeIdAndYearlyId(Long nodeId, Long yearlyId) {
        //1.查询节点
        CollegeClass node = this.getById(nodeId);
        if(node == null){
            throw new ServiceException("节点不存在");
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
        return null;
    }

    @Override
    public boolean isNodeBelongsToUser(Long nodeId) {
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
    public List<TreeNode> getAwardsNumberNode() {
        //获取用户当前拥有的节点
        List<TreeNode> treeNode = this.getTreeNode();
        if(CollUtil.isEmpty(treeNode)){
            return Collections.emptyList();
        }
        //递归去除班级节点
        for (TreeNode node : treeNode){
            recursionRemoveClassNode(node);
        }
        return treeNode;
    }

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
    public PageDTO<MajorRankVo> getMajorRanking(Long nodeId, Long yearlyId) {
        //校验参数,并且校验当节点是否属于当前用户
        checkNodeIdAndYearlyId(nodeId, yearlyId);
        //1.查询申请表
        List<AnnuPrizeApply> list = getApplyRanking(nodeId, yearlyId);
        //2.根据申请表查询成绩表 key:申请表id value:成绩表List集合
        Map<Long,List<Scores>> scoreMap= getScoreRanking(list);
        //3.根据用户id查询用户表
        Map<Long, SysUser> userMap = getUserRanking(list);
        //3.数据封装
        List<MajorRankVo> voList = list.stream()
                .map(e -> {
                    //1.基本信息
                    MajorRankVo vo = toMajorRankVoForAnnuPrizeApply(e);
                    //2.成绩信息
                    List<ScoresVo> scoresVoList = toScoresList(scoreMap.get(e.getAnnuPrizeApplyId()));
                    vo.setScoresList(scoresVoList);
                    //3.账号和项目
                    vo.setUserName(userMap.get(e.getStudnetUserId()).getUserName())
                            .setNickName(userMap.get(e.getStudnetUserId()).getNickName());
                    return vo;
                }).collect(Collectors.toList());

        return null;
    }

    /**
     * 根据用户id查询用户表
     * @param list
     * @return map key:用户id value:用户信息
     */
    private Map<Long, SysUser> getUserRanking(List<AnnuPrizeApply> list) {
        List<Long> ids = list.stream().map(e -> e.getStudnetUserId()).collect(Collectors.toList());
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
        scoresVo.setLessonProgramNumber(bean.getLessonProgramNumber());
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
    public static MajorRankVo toMajorRankVoForAnnuPrizeApply(AnnuPrizeApply bean) {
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
    private Map<Long,List<Scores>> getScoreRanking(List<AnnuPrizeApply> list) {
        //1.转申请表id
        List<Long> ids = list.stream().map(e -> e.getAnnuPrizeId()).collect(Collectors.toList());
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
     * @param nodeId
     * @param yearlyId
     * @return List<AnnuPrizeApply>
     */
    private List<AnnuPrizeApply> getApplyRanking(Long nodeId, Long yearlyId) {
        List<AnnuPrizeApply> applyList = annuPrizeApplyMapper.selectList(
                new LambdaQueryWrapper<AnnuPrizeApply>()
                        .eq(AnnuPrizeApply::getMajorId, nodeId)//从专业节点查看搜索列表
                        .eq(AnnuPrizeApply::getAnnuPrizeId, yearlyId)
        );
        return applyList;
    }

    /**
     * 校验年度和节点
     * @param nodeId 节点id
     * @param yearlyId 年度id
     */
    private void checkNodeIdAndYearlyId(Long nodeId, Long yearlyId) {
        //节点类型校验
        CollegeClass aClass = this.getById(nodeId);
        if (aClass == null) {
            throw new ServiceException("节点不存在");
        }
        if (NodeType.fromCode(aClass.getType()) != NodeType.MAJOR){
            throw new ServiceException("查询节点类型错误,查看申请列表只能专业节点可以进行查看");
        }

        if(!this.isNodeBelongsToUser(nodeId)){
            throw new ServiceException("查询节点不属于当前用户,无法查看");
        }

        AnnuPrize annuPrize = annuPrizeService.getById(yearlyId);
        if (annuPrize == null) {
            throw new ServiceException("年份不存在");
        }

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
    private boolean hasRole(SysRoleEnum... sysRoleEnums) {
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
}

