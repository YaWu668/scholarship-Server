package com.xk.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.lang.Assert;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cms.common.core.exception.ServiceException;
import com.cms.common.core.utils.ExcelUtils;
import com.cms.common.core.web.domain.Response;
import com.cms.common.security.utils.SecurityUtils;
import com.cms.system.api.domain.pojo.SysRole;
import com.cms.system.api.domain.pojo.SysUserRole;
import com.xk.domain.dto.AddExamEligibilityDto;
import com.xk.domain.dto.ExamEligibilityDto;
import com.xk.domain.dto.ExamEligibilityExcelDto;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.query.PageQuery;
import com.xk.domain.vo.ExamEligibilityVo;
import com.xk.domain.vo.YearTypeVo;
import com.xk.entity.ExamEligibility;
import com.xk.entity.StructurePersonnelImportDTO;
import com.xk.entity.User;
import com.xk.entity.YearType;
import com.xk.enums.SysRoleEnum;
import com.xk.mapper.ExamEligibilityMapper;
import com.xk.service.ExamEligibilityService;
import com.xk.service.SysRoleService;
import com.xk.service.UserService;
import com.xk.service.YearTypeService;
import com.xk.utils.BeanCopyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 考试资格表(ExamEligibility)表服务实现类
 *
 * @author YaWu
 * @since 2024-12-14 23:59:12
 */
@Service("examEligibilityService")
@RequiredArgsConstructor
public class ExamEligibilityServiceImpl extends ServiceImpl<ExamEligibilityMapper, ExamEligibility> implements ExamEligibilityService {
    /**
     * 年度类型服务
     */
    private final YearTypeService yearTypeService;
    /**
     * 用户服务
     */
    private final UserService userService;
    /**
     * 角色服务
     */
    private final SysRoleService sysRoleService;
    /**
     * 用户角色对照服务
     */
    private final SysUserRoleServiceImpl sysUserRoleService;

    @Override
    public PageDTO<ExamEligibilityVo> getExamEligibilityList(ExamEligibilityDto examEligibilityDto) {
        //1.条件构造
        LambdaQueryWrapper<ExamEligibility> queryWrapper = new LambdaQueryWrapper<ExamEligibility>()
                .like(StrUtil.isNotBlank(examEligibilityDto.getUserName()), ExamEligibility::getUserName, examEligibilityDto.getUserName())
                .like(StrUtil.isNotBlank(examEligibilityDto.getNickName()), ExamEligibility::getNickName, examEligibilityDto.getNickName())
                .like(StrUtil.isNotBlank(examEligibilityDto.getYearTypeName()), ExamEligibility::getYearTypeName, examEligibilityDto.getYearTypeName());
        //2.分页查询
        Page<ExamEligibility> page = examEligibilityDto.toMpPageDefaultSortByCreateTimeDesc();
        //3.返回结果
        this.page(page, queryWrapper);
        return PageDTO.of(page,ExamEligibilityVo.class);
    }

    @Override
    public Response addExamEligibility(AddExamEligibilityDto addExamEligibilityDto) {
        //用户信息转为list
        ArrayList<String> list = new ArrayList<>();
        list.add(addExamEligibilityDto.getUserName());
        //2.写入数据库
        boolean b = this.addExamEligibility(addExamEligibilityDto.getYearTypeId(), list);
        if (b) {
            return Response.success();
        }
        return Response.error("添加失败");
    }

    @Override
    public boolean addExamEligibility(Long yearTypeId, List<String> userNames) {
        if (userNames == null || userNames.isEmpty()) {
            throw new ServiceException("用户账号不能为空",400);
        }
        Set<String> UserNameSet = userNames.stream()
                .collect(Collectors.toSet());
        //1.校验年度id
        if (yearTypeId == null) {
            throw new ServiceException("年度id不可以为null", 400);
        }
        List<YearType> list = yearTypeService.lambdaQuery()
                .eq(YearType::getYearTypeId, yearTypeId)
                .list();
        if (list == null || list.size() <= 0) {
            throw new ServiceException("年度不存在");
        }
        //2.校验学号是否存在
        userService.checkUserName(userNames);
        //3.获取年度信息
        YearType yearType = list.get(0);
        //4.获取用户信息list
        List<User> users = userService.lambdaQuery()
                .in(User::getUserName, userNames)
                .list();
        List<User> doesNotExistUserName = users.stream()
                .filter(user -> !UserNameSet.contains(user.getUserName()))
                .collect(Collectors.toList());
        if (!doesNotExistUserName.isEmpty()){
            throw new ServiceException("以下用户账号不存在: " + doesNotExistUserName.stream().map(User::getUserName).collect(Collectors.joining(", ")),400);
        }
        //5.把用户信息和年度信息转为考试资格信息
        List<ExamEligibility> eligibilities = BeanCopyUtils.copyBeans(users, ExamEligibility.class);
        eligibilities.stream()
                .forEach(e->{
                    e.setYearTypeId(yearType.getYearTypeId());
                    e.setYearTypeName(yearType.getYearTypeName());
                });
        //6.判断用户id和年度id是否重复
        List<ExamEligibility> repeatList= this.lambdaQuery()
                .in(ExamEligibility::getUserId, users.stream().map(User::getUserId).collect(Collectors.toList()))
                .eq(ExamEligibility::getYearTypeId, yearTypeId)
                .list();
        if (repeatList.size() > 0) {
            StringBuffer sb = new StringBuffer();
            repeatList.forEach(e->{
                // 账号:xxx 和 用户名:xxx
                sb.append("账号:").append(e.getUserName()).append(" 和 用户名:").append(e.getNickName()).append(" \n");
            });
            throw new ServiceException("该年度下已存在该用户\n"+sb, 400);
        }

        //6.写入数据库
        boolean b = this.saveBatch(eligibilities);
        if (b) {
            return true;
        }
        return false;
    }

    @Override
    public String importExamEligibility(MultipartFile file, Long yearTypeId) {
        Assert.notNull(yearTypeId, () -> new ServiceException("年度id不可以为空", 400));
        if (!sysRoleService.hasRole(SysRoleEnum.ADMIN, SysRoleEnum.QU_ADMIN)) {
            throw new ServiceException("只有管理员拥有导入考试资格的权限", 400);
        }
        List<ExamEligibilityExcelDto> dtos;
        try {
            dtos = ExcelUtils.read(file, ExamEligibilityExcelDto.class);
        } catch (IOException e) {
            throw new ServiceException("解析excel出错" + e.getMessage(), 400);
        }
        // 校验文件中是否有空字段
        checkFieldBlank(dtos);
        // 校验数据是否有学生角色
        Map<String, User> usernameUserMap = checkStudentRole(dtos);
        // 校验学生学号与姓名是否匹配
        checkStudentNickName(dtos, usernameUserMap);
        // 校验年度信息是否存在，且是否已过期
        YearType yearType = checkYearType(yearTypeId);
        // 存入考试资格表
        return saveExamEligibility(dtos, yearType, usernameUserMap);
    }

    @Override
    public boolean getExamEligibilityTemplate(HttpServletResponse response) {
        try {
            ExcelUtils.write(response, "年度考试资格批量导入模板", "模板", ExamEligibilityExcelDto.class, new  ArrayList<>());
        } catch (IOException e) {
            return false;
        }
        return true;
    }


    @Override
    public PageDTO<YearTypeVo> getMyExamEligibilityList(PageQuery pageQuery) {
        //1.获取自己的ID
        Long userId = SecurityUtils.getUserId();
        //2.获取自己的考试资格
        List<ExamEligibility> ExamEligibilityList = this.lambdaQuery()
                .eq(ExamEligibility::getUserId, userId)
                .list();
        //转为年度id
        List<Long> yearTypeIds = ExamEligibilityList.stream()
                .map(e -> e.getYearTypeId())
                .distinct()
                .collect(Collectors.toList());
        //3.启动分页查看年度列表
        Page<YearType> page = pageQuery.toMpPageDefaultSortByCreateTimeDesc();
        LambdaQueryWrapper<YearType> queryWrapper = new LambdaQueryWrapper<YearType>()
                .in(YearType::getYearTypeId, yearTypeIds);
        yearTypeService.page(page, queryWrapper);
        //4.返回结果
        return PageDTO.of(page,e->{
            YearTypeVo yearTypeVo = BeanCopyUtils.copyBean(e, YearTypeVo.class);
            yearTypeVo.setBeginTime(DateUtil.formatDateTime(e.getBeginTime()))
                    .setEndTime(DateUtil.formatDateTime(e.getEndTime()))
                    .setCreateTime(DateUtil.formatDateTime(e.getCreateTime()))
                    .setUpdateTime(DateUtil.formatDateTime(e.getUpdateTime()));
            return yearTypeVo;
        });
    }


    /**
     * 校验学生学号与姓名是否匹配
     * @param dtos 文件中的数据
     * @param usernameUserMap 用户信息
     */
    private void checkStudentNickName(List<ExamEligibilityExcelDto> dtos, Map<String, User> usernameUserMap) {
        List<String> message = new ArrayList<>();
        for (int i = 0; i < dtos.size(); i++) {
            ExamEligibilityExcelDto dto = dtos.get(i);
            if (!StrUtil.equals(dto.getNickName(), usernameUserMap.get(dto.getUserName()).getNickName())) {
                message.add("第" + (i + 2) + "行");
            }
        }
        if (CollUtil.isNotEmpty(message)) {
            throw new ServiceException("以下学生学号与姓名不匹配：" + String.join("，", message), 400);
        }
    }

    /**
     * 存入考试资格表
     * @param dtos 文件中的数据
     * @param yearType 年度信息
     * @param usernameUserMap 用户信息
     * @return 返回错误信息
     */
    private String saveExamEligibility(List<ExamEligibilityExcelDto> dtos, YearType yearType,
                                       Map<String, User> usernameUserMap) {
        // 查询已存在的考试资格
        Set<Long> userIds = usernameUserMap.values().stream().map(User::getUserId).collect(Collectors.toSet());
        List<ExamEligibility> existsList = this.lambdaQuery().eq(ExamEligibility::getYearTypeId, yearType.getYearTypeId())
                .in(ExamEligibility::getUserId, userIds).list();
        // 存入考试资格表
        List<String> message = new ArrayList<>();
        for (int i = 0; i < dtos.size(); i++) {
            ExamEligibilityExcelDto dto = dtos.get(i);
            User user = usernameUserMap.get(dto.getUserName());
            ExamEligibility examEligibility = new ExamEligibility();
            examEligibility.setUserId(user.getUserId());
            examEligibility.setUserName(user.getUserName());
            examEligibility.setNickName(user.getNickName());
            examEligibility.setYearTypeId(yearType.getYearTypeId());
            examEligibility.setYearTypeName(yearType.getYearTypeName());
            if (existsList.stream().anyMatch(e -> e.getUserId().equals(user.getUserId())
                    && e.getYearTypeId().equals(yearType.getYearTypeId()))) {
                // 已存在考试资格给出提示，不会重复存入
                message.add("第" + (i + 2) + "行");
            } else {
                // 不存在考试资格才存入
                this.save(examEligibility);
            }
        }
        return CollUtil.isNotEmpty(message) ? "以下学生已存在考试资格，已忽略：" + String.join("，", message) : null;
    }

    /**
     * 校验年度信息是否存在
     * @param yearTypeId 年度id
     * @return 返回年度信息
     */
    private YearType checkYearType(Long yearTypeId) {
        List<YearType> yearTypes = yearTypeService.lambdaQuery().eq(YearType::getYearTypeId, yearTypeId).list();
        if (CollUtil.isEmpty(yearTypes)) {
            throw new ServiceException("年度信息不存在", 400);
        }
        if (yearTypes.get(0).getEndTime().before(new Date())) {
            throw new ServiceException("年度已过期", 400);
        }
        return yearTypes.get(0);
    }

    /**
     * 校验数据是否有学生角色
     * @param dtos 文件中的数据
     */
    private Map<String, User> checkStudentRole(List<ExamEligibilityExcelDto> dtos) {
        // 查询学生的用户信息、角色信息
        Set<String> usernames = dtos.stream().map(ExamEligibilityExcelDto::getUserName).collect(Collectors.toSet());
        List<User> users = userService.lambdaQuery().in(User::getUserName, usernames).list();
        if (CollUtil.isEmpty(users)) {
            throw new ServiceException("文件中的学生全部找不到合法用户信息", 400);
        }
        Set<Long> userIds = users.stream().map(User::getUserId).collect(Collectors.toSet());
        List<SysUserRole> userRoles = sysUserRoleService.lambdaQuery().in(SysUserRole::getUserId, userIds).list();
        SysRole studentRole = sysRoleService.lambdaQuery().eq(SysRole::getRoleKey, SysRoleEnum.STUDENT.getRoleKey()).one();
        // 把所有拥有studentRole的username取出来，合并成一个set
        Set<String> studentUsernames = userRoles.stream()
                .filter(userRole -> userRole.getRoleId().equals(studentRole.getRoleId()))
                .map(userRole -> users.stream()
                        .filter(user -> user.getUserId().equals(userRole.getUserId()))
                        .map(User::getUserName)
                        .findFirst()
                        .orElse(null))
                .collect(Collectors.toSet());
        // 检查文件中的每一行数据是否有学生角色
        List<String> messages = new ArrayList<>();
        for (int i = 0; i < dtos.size(); i++) {
            ExamEligibilityExcelDto dto = dtos.get(i);
            if (!studentUsernames.contains(dto.getUserName())) {
                messages.add("第" + (i + 2) + "行");
            }
        }
        if (CollUtil.isNotEmpty(messages)) {
            throw new ServiceException("以下学生没有学生角色，不可导入考试资格：" + String.join("，", messages), 400);
        }
        return users.stream().collect(Collectors.toMap(User::getUserName, user -> user));
    }

    /**
     * 校验文件中是否有空字段
     * @param dtos 文件中的数据
     */
    private void checkFieldBlank(List<ExamEligibilityExcelDto> dtos) {
        // 校验每一行数据是否有空字段
        List<String> messages = new ArrayList<>();
        for (int i = 0; i < dtos.size(); i++) {
            List<String> rowMsg = new ArrayList<>();
            ExamEligibilityExcelDto dto = dtos.get(i);
            if (StrUtil.isBlank(dto.getUserName())) {
                rowMsg.add("学生学号");
            }
            if (StrUtil.isBlank(dto.getNickName())) {
                rowMsg.add("学生姓名");
            }
            if (CollUtil.isNotEmpty(rowMsg)) {
                messages.add("第" + (i + 2) + "行的" + String.join("、", rowMsg));
            }
        }
        if (CollUtil.isNotEmpty(messages)) {
            throw new ServiceException("文件中存在空数据：" + String.join("，", messages), 400);
        }
    }
}

