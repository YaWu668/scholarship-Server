package com.xk.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ArrayUtil;
import com.alibaba.excel.util.StringUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cms.common.core.exception.ServiceException;
import com.cms.common.core.web.domain.Response;
import com.cms.common.security.utils.SecurityUtils;
import com.cms.system.api.domain.pojo.SysRole;
import com.cms.system.api.domain.pojo.SysUserRole;
import com.xk.constant.DictTypeConstant;
import com.xk.domain.dto.CollegeClassDto;
import com.xk.domain.dto.CreateClassDto;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.vo.CollegeClassVo;
import com.xk.entity.CollegeClass;
import com.xk.enums.UserRoleEnum;
import com.xk.mapper.CollegeClassMapper;
import com.xk.service.CollegeClassService;
import com.xk.service.DictDataService;
import com.xk.service.SysRoleService;
import com.xk.service.SysUserRoleService;
import com.xk.utils.BeanCopyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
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
     * 字典数据表
     */
    private final DictDataService dictDataService;

    @Override
    @Transactional
    public Response createClass(CreateClassDto createClassDto) {
        if (!hasRole(UserRoleEnum.ADMIN)) {
            throw new ServiceException("只有管理员拥有创建班级的权限", 400);
        }
        if (!dictDataService.checkDictData(createClassDto.getCollegeVlaue(), DictTypeConstant.COLLEGE)) {
            throw new ServiceException("学院不存在", 400);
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

    /**
     * 查询当前登录用户拥有的角色列表
     * @return
     */
    private List<SysRole> selectUserRoles() {
        LambdaQueryWrapper<SysUserRole> userRoleWrapper = new LambdaQueryWrapper<>();
        userRoleWrapper.eq(SysUserRole::getUserId, SecurityUtils.getUserId());
        List<SysUserRole> sysUserRoles = sysUserRoleService.list(userRoleWrapper);
        List<SysRole> sysRoles = null;
        if (CollUtil.isNotEmpty(sysUserRoles)) {
            Set<Long> roleIds = sysUserRoles.stream().map(SysUserRole::getRoleId).collect(Collectors.toSet());
            sysRoles = sysRoleService.listByIds(roleIds);
        }
        return sysRoles;
    }

    /**
     * 判断当前用户是否有角色
     * @param sysRoles
     * @param userRole
     * @return
     */
    private boolean hasRole(UserRoleEnum userRole) {
        LambdaQueryWrapper<SysUserRole> userRoleWrapper = new LambdaQueryWrapper<>();
        userRoleWrapper.eq(SysUserRole::getUserId, SecurityUtils.getUserId());
        List<SysUserRole> sysUserRoles = sysUserRoleService.list(userRoleWrapper);
        if (CollUtil.isNotEmpty(sysUserRoles)) {
            Set<Long> roleIds = sysUserRoles.stream().map(SysUserRole::getRoleId).collect(Collectors.toSet());
            List<SysRole> sysRoles = sysRoleService.listByIds(roleIds);
            if (CollUtil.isNotEmpty(sysRoles)) {
                for (SysRole sysRole : sysRoles) {
                    if (ArrayUtil.contains(userRole.getRoleKeys(), sysRole.getRoleKey())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}

