package com.xk.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.excel.util.StringUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cms.common.core.exception.ServiceException;
import com.cms.common.core.utils.ExcelUtils;
import com.cms.common.core.web.domain.Response;
import com.cms.common.security.utils.SecurityUtils;
import com.cms.system.api.domain.pojo.SysRole;
import com.cms.system.api.domain.pojo.SysUser;
import com.cms.system.api.domain.pojo.SysUserRole;
import com.xk.constant.DictTypeConstant;
import com.xk.domain.dto.BatchDeleteStudentTeacherDto;
import com.xk.domain.dto.CollegeClassDto;
import com.xk.domain.dto.CreateClassDto;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.dto.TeacherStudentDto;
import com.xk.domain.vo.CollegeClassDetailVo;
import com.xk.domain.vo.CollegeClassVo;
import com.xk.domain.vo.SysUserVo;
import com.xk.entity.CollegeClass;
import com.xk.entity.StudentClass;
import com.xk.entity.TeacherClass;
import com.xk.enums.SysRoleEnum;
import com.xk.mapper.CollegeClassMapper;
import com.xk.service.CollegeClassService;
import com.xk.service.DictDataService;
import com.xk.service.StudentClassService;
import com.xk.service.SysRoleService;
import com.xk.service.SysUserRoleService;
import com.xk.service.SysUserService;
import com.xk.service.TeacherClassService;
import com.xk.utils.BeanCopyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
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
        //分页查询
        Page<CollegeClass> page = collegeClassDto.toMpPage();
        //条件查询
        // 构建查询条件和分页对象
        LambdaQueryWrapper<CollegeClass> wrapper = Wrappers.lambdaQuery(CollegeClass.class)
                .like(StringUtils.isNotBlank(collegeClassDto.getCollegeName()), CollegeClass::getCollegeName, collegeClassDto.getCollegeName())
                .eq(collegeClassDto.getCollegeVlaue() != null, CollegeClass::getCollegeVlaue, collegeClassDto.getCollegeVlaue());
        //执行分页查询
        this.page(page, wrapper);
        return PageDTO.of(page, e -> {
            CollegeClassVo classVo = BeanCopyUtils.copyBean(e, CollegeClassVo.class);
            classVo.setCreateTime( DateUtil.formatDateTime(e.getCreateTime()));
            return classVo;
        });
    }

    @Override
    @Transactional
    public void importTeacherStudent(MultipartFile file) {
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
        // 查询班级
        List<CollegeClass> collegeClasses = selectCollegeClasses(tsDtos);
        Map<String, Long> collegeNameMap = collegeClasses.stream().collect(Collectors.toMap(CollegeClass::getCollegeName, CollegeClass::getCollegeClassId));
        Map<Long, String> collegeIdMap = collegeClasses.stream().collect(Collectors.toMap(CollegeClass::getCollegeClassId, CollegeClass::getCollegeName));
        // 查询学生老师user数据
        List<SysUser> sysUsers = selectStuTeaUsers(tsDtos);
        Map<String, Long> userNameMap = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserName, SysUser::getUserId));
        Map<Long, String> userIdMap = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getUserName));
        // 校验学生老师的userName存在与否，以及填写的姓名是否正确，以及学生、老师是否有对应的权限
        checkStudentTeacherRole(sysUsers, tsDtos);
        // 校验学生、老师班级对照表数据是否重复
        checkStudentTeacherDuplicate(collegeNameMap, collegeIdMap, userNameMap, userIdMap, tsDtos);
        // 校验学生只能绑定一个班级
        checkStudentInOneClass(userNameMap, userIdMap, tsDtos);
        // 写入学生、老师班级对照表
        List<StudentClass> studentClasses = new ArrayList<>();
        List<TeacherClass> teacherClasses = new ArrayList<>();
        for (TeacherStudentDto tsDto : tsDtos) {
            studentClasses.add(new StudentClass()
                    .setCollegeClassId(collegeNameMap.get(tsDto.getCollegeName()))
                    .setUserId(userNameMap.get(tsDto.getStudentUserName())));
            teacherClasses.add(new TeacherClass()
                    .setCollegeClassId(collegeNameMap.get(tsDto.getCollegeName()))
                    .setUserId(userNameMap.get(tsDto.getTeacherUserName())));
        }
        studentClassService.saveBatch(studentClasses);
        teacherClassService.saveBatch(teacherClasses);
    }

    @Override
    @Transactional
    public void batchDeleteTeacherStudent(BatchDeleteStudentTeacherDto deleteDto) {
        if (!hasRole(SysRoleEnum.ADMIN, SysRoleEnum.QU_ADMIN)) {
            throw new ServiceException("只有管理员拥有删除学生老师数据的权限", 400);
        }
        if (0 == deleteDto.getIsStudent()) {
            LambdaQueryWrapper<StudentClass> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(StudentClass::getCollegeClassId, deleteDto.getCollegeClassId())
                    .in(StudentClass::getUserId, deleteDto.getUserIds());
            studentClassService.remove(wrapper);
        } else if (1 == deleteDto.getIsStudent()) {
            LambdaQueryWrapper<TeacherClass> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(TeacherClass::getCollegeClassId, deleteDto.getCollegeClassId())
                    .in(TeacherClass::getUserId, deleteDto.getUserIds());
            teacherClassService.remove(wrapper);
        } else {
            throw new ServiceException("是否为学生字段值只能为0或1", 400);
        }
    }

    @Override
    public CollegeClassDetailVo queryClassTeacherStudents(Long collegeClassId) {
        if (!hasRole(SysRoleEnum.ADMIN, SysRoleEnum.QU_ADMIN)) {
            throw new ServiceException("只有管理员拥有查看班级数据的权限", 400);
        }
        CollegeClass collegeClass = this.getById(collegeClassId);
        if (collegeClass == null) {
            throw new ServiceException("班级不存在", 400);
        }
        List<SysUserVo> teacherVOs = selectTeacherVos(collegeClassId);
        List<SysUserVo> studentVOs = selectStudentVos(collegeClassId);
        CollegeClassDetailVo vo = new CollegeClassDetailVo();
        vo.setCollegeClassId(collegeClassId);
        vo.setCollegeName(collegeClass.getCollegeName());
        vo.setTeachers(teacherVOs);
        vo.setStudents(studentVOs);
        return vo;
    }

    /**
     * 查询学生列表
     * @param collegeClassId
     * @return
     */
    private List<SysUserVo> selectStudentVos(Long collegeClassId) {
        LambdaQueryWrapper<StudentClass> studentWrapper = new LambdaQueryWrapper<>();
        studentWrapper.eq(StudentClass::getCollegeClassId, collegeClassId);
        List<StudentClass> studentClasses = studentClassService.list(studentWrapper);
        if (CollUtil.isNotEmpty(studentClasses)) {
            Set<Long> userIds = studentClasses.stream().map(StudentClass::getUserId).collect(Collectors.toSet());
            List<SysUser> students = sysUserService.listByIds(userIds);
            students.sort(Comparator.comparing(SysUser::getUserName));
            return BeanCopyUtils.copyBeans(students, SysUserVo.class);
        }
        return new ArrayList<>();
    }

    /**
     * 查询老师列表
     * @param collegeClassId
     * @return
     */
    private List<SysUserVo> selectTeacherVos(Long collegeClassId) {
        LambdaQueryWrapper<TeacherClass> teacherWrapper = new LambdaQueryWrapper<>();
        teacherWrapper.eq(TeacherClass::getCollegeClassId, collegeClassId);
        List<TeacherClass> teacherClasses = teacherClassService.list(teacherWrapper);
        if (CollUtil.isNotEmpty(teacherClasses)) {
            Set<Long> userIds = teacherClasses.stream().map(TeacherClass::getUserId).collect(Collectors.toSet());
            List<SysUser> teachers = sysUserService.listByIds(userIds);
            teachers.sort(Comparator.comparing(SysUser::getUserName));
            return BeanCopyUtils.copyBeans(teachers, SysUserVo.class);
        }
        return new ArrayList<>();
    }

    /**
     * 校验学生只能绑定一个班级
     * @param userMap
     * @param userIdMap
     * @param tsDtos
     */
    private void checkStudentInOneClass(Map<String, Long> userMap, Map<Long, String> userIdMap, List<TeacherStudentDto> tsDtos) {
        // 校验文件中学号不能重复
        Set<String> msgStudent = new HashSet<>();
        Set<String> dupStudent = new HashSet<>();
        for (TeacherStudentDto tsDto : tsDtos) {
            if (dupStudent.contains(tsDto.getStudentUserName())) {
                msgStudent.add(tsDto.getStudentUserName());
            }
            dupStudent.add(tsDto.getStudentUserName());
        }
        if (CollUtil.isNotEmpty(msgStudent)) {
            throw new ServiceException("一个学生不能绑定在多个班级中，学号：" + StrUtil.join(",", msgStudent), 400);
        }

        // 校验数据库中学号是否已经绑定了班级了
        Set<Long> stuUserIds = tsDtos.stream().map(t -> userMap.get(t.getStudentUserName())).collect(Collectors.toSet());
        LambdaQueryWrapper<StudentClass> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(StudentClass::getUserId, stuUserIds);
        List<StudentClass> studentClasses = studentClassService.list(wrapper);
        if (CollUtil.isNotEmpty(studentClasses)) {
            Set<String> dupStuNames = studentClasses.stream().map(t -> userIdMap.get(t.getUserId())).collect(Collectors.toSet());
            throw new ServiceException("以下学生已经绑定过班级了，学号：" + StrUtil.join(",", dupStuNames), 400);
        }
    }

    /**
     * 校验学生、老师班级对照表数据是否重复
     * @param collegeMap
     * @param collegeIdMap
     * @param userMap
     * @param userIdMap
     * @param tsDtos
     */
    private void checkStudentTeacherDuplicate(Map<String, Long> collegeMap, Map<Long, String> collegeIdMap,
            Map<String, Long> userMap, Map<Long, String> userIdMap, List<TeacherStudentDto> tsDtos) {
        // 文件中的班级-老师-学生关系不能重复
        Set<String> msgkeys = new HashSet<>();
        Set<String> dupKeys = new HashSet<>();
        for (TeacherStudentDto tsDto : tsDtos) {
            String dupKey = StrUtil.join("-", tsDto.getCollegeName(), tsDto.getTeacherUserName(), tsDto.getStudentUserName());
            if (dupKeys.contains(dupKey)) {
                msgkeys.add(dupKey);
            }
            dupKeys.add(dupKey);
        }
        if (CollUtil.isNotEmpty(msgkeys)) {
            throw new ServiceException("文件中存在重复的班级-老师-学生关系：" + StrUtil.join("，", msgkeys), 400);
        }

        // 校验数据库中已存在的老师、学生班级对照数据
        Map<Long, Set<Long>> classStudentIdMap = new HashMap<>();
        Map<Long, Set<Long>> classTeacherIdMap = new HashMap<>();
        for (TeacherStudentDto tsDto : tsDtos) {
            Set<Long> stuIds = classStudentIdMap.computeIfAbsent(collegeMap.get(tsDto.getCollegeName()), k -> new HashSet<>());
            stuIds.add(userMap.get(tsDto.getStudentUserName()));
            Set<Long> teaIds = classTeacherIdMap.computeIfAbsent(collegeMap.get(tsDto.getCollegeName()), k -> new HashSet<>());
            teaIds.add(userMap.get(tsDto.getTeacherUserName()));
        }
        for (Map.Entry<Long, Set<Long>> entry : classStudentIdMap.entrySet()) {
            LambdaQueryWrapper<StudentClass> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(StudentClass::getCollegeClassId, entry.getKey())
                    .in(StudentClass::getUserId, entry.getValue());
            List<StudentClass> list = studentClassService.list(wrapper);
            if (CollUtil.isNotEmpty(list)) {
                String dupMsg = StrUtil.join("，",
                        list.stream().map(t -> "班级:" + collegeIdMap.get(t.getCollegeClassId())
                                + "-学生学号:" + userIdMap.get(t.getUserId())).collect(Collectors.toSet()));
                throw new ServiceException("存在重复的学生-班级已绑定数据：" + dupMsg, 400);
            }
        }
        for (Map.Entry<Long, Set<Long>> entry : classTeacherIdMap.entrySet()) {
            LambdaQueryWrapper<TeacherClass> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(TeacherClass::getCollegeClassId, entry.getKey())
                    .in(TeacherClass::getUserId, entry.getValue());
            List<TeacherClass> list = teacherClassService.list(wrapper);
            if (CollUtil.isNotEmpty(list)) {
                String dupMsg = StrUtil.join("，",
                        list.stream().map(t -> "班级id:" + collegeIdMap.get(t.getCollegeClassId())
                                + "-老师工号:" + userIdMap.get(t.getUserId())).collect(Collectors.toSet()));
                throw new ServiceException("存在重复的老师-班级已绑定数据：" + dupMsg, 400);
            }
        }
    }

    /**
     * 查询学生老师user数据
     * @param tsDtos
     * @return
     */
    private List<SysUser> selectStuTeaUsers(List<TeacherStudentDto> tsDtos) {
        Set<String> stuUserNames = tsDtos.stream().map(TeacherStudentDto::getStudentUserName).collect(Collectors.toSet());
        Set<String> teaUserNames = tsDtos.stream().map(TeacherStudentDto::getTeacherUserName).collect(Collectors.toSet());
        Set<String> allUserNames = new HashSet<>();
        CollUtil.addAll(allUserNames, stuUserNames);
        CollUtil.addAll(allUserNames, teaUserNames);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(SysUser::getUserName, allUserNames);
        List<SysUser> sysUsers = sysUserService.list(wrapper);
        if (CollUtil.isEmpty(sysUsers)) {
            throw new ServiceException("用户数据为空", 400);
        }
        // 校验学生学号是否存在
        Set<String> userNames = sysUsers.stream().map(SysUser::getUserName).collect(Collectors.toSet());
        Set<String> notExistStuUserNames = new HashSet<>();
        for (String stuUserName : stuUserNames) {
            if (!CollUtil.contains(userNames, stuUserName)) {
                notExistStuUserNames.add(stuUserName);
            }
        }
        if (CollUtil.isNotEmpty(notExistStuUserNames)) {
            throw new ServiceException("以下学生学号不存在：" + StrUtil.join("，", notExistStuUserNames), 400);
        }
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
        // 校验学生、老师姓名是否正确
        Set<String> wrongStuUserNames = new HashSet<>();
        Set<String> wrongTesUserNames = new HashSet<>();
        Map<String, String> userNickNameMap = sysUsers.stream().collect(Collectors.toMap(SysUser::getUserName, SysUser::getNickName));
        for (TeacherStudentDto tsDto : tsDtos) {
            if (!StrUtil.equals(tsDto.getStudentNickName(), userNickNameMap.get(tsDto.getStudentUserName()))) {
                wrongStuUserNames.add(tsDto.getStudentUserName());
            }
            if (!StrUtil.equals(tsDto.getTeacherNickName(), userNickNameMap.get(tsDto.getTeacherUserName()))) {
                wrongTesUserNames.add(tsDto.getTeacherUserName());
            }
        }
        if (CollUtil.isNotEmpty(wrongStuUserNames)) {
            throw new ServiceException("学生姓名填写错误，学号：" + StrUtil.join("，", wrongStuUserNames), 400);
        }
        if (CollUtil.isNotEmpty(wrongTesUserNames)) {
            throw new ServiceException("老师姓名填写错误，工号：" + StrUtil.join("，", wrongTesUserNames), 400);
        }
        return sysUsers;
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

        Set<String> noRoleStuUserNames = new HashSet<>();
        Set<String> noRoleTesUserNames = new HashSet<>();
        for (TeacherStudentDto tsDto : tsDtos) {
            SysUser student = userNameMap.get(tsDto.getStudentUserName());
            if (userRoleKeyMap.get(student.getUserId()) == null
                    || !userRoleKeyMap.get(student.getUserId()).contains(SysRoleEnum.STUDNET.getRoleKey())) {
                noRoleStuUserNames.add(tsDto.getStudentUserName());
            }
            SysUser teacher = userNameMap.get(tsDto.getTeacherUserName());
            if (userRoleKeyMap.get(teacher.getUserId()) == null
                    || !userRoleKeyMap.get(teacher.getUserId()).contains(SysRoleEnum.TEACHER.getRoleKey())) {
                noRoleTesUserNames.add(tsDto.getTeacherUserName());
            }
        }
        if (CollUtil.isNotEmpty(noRoleStuUserNames)) {
            throw new ServiceException("以下学生没有学生权限，学号：" + StrUtil.join("，", noRoleStuUserNames), 400);
        }
        if (CollUtil.isNotEmpty(noRoleTesUserNames)) {
            throw new ServiceException("以下老师没有老师权限，工号：" + StrUtil.join("，", noRoleTesUserNames), 400);
        }
    }

    /**
     * 查询班级
     * @param teacherStudentDtos
     * @return
     */
    private List<CollegeClass> selectCollegeClasses(List<TeacherStudentDto> teacherStudentDtos) {
        Set<String> inputCollegeNames = teacherStudentDtos.stream().map(TeacherStudentDto::getCollegeName).collect(Collectors.toSet());
        LambdaQueryWrapper<CollegeClass> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(CollegeClass::getCollegeName, inputCollegeNames);
        List<CollegeClass> collegeClasses = this.list(wrapper);
        // 校验班级是否存在
        List<String> notExistNames = new ArrayList<>();
        Set<String> dbCollegeNames = collegeClasses.stream().map(CollegeClass::getCollegeName).collect(Collectors.toSet());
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
     * @param sysRoles
     * @param userRole
     * @return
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
     * @param userIds
     * @param userRole
     * @return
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

