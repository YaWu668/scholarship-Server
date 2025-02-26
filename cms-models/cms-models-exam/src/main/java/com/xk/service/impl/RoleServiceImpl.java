package com.xk.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cms.common.core.exception.ServiceException;
import com.xk.mapper.RoleMapper;
import com.xk.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.xk.entity.Role;

/**
 * 角色信息表(Role)表服务实现类
 *
 * @author yawu
 * @since 2025-02-26 18:41:36
 */
@RequiredArgsConstructor
@Service("roleService")
public class RoleServiceImpl extends ServiceImpl<RoleMapper, Role> implements RoleService {
    @Override
    public Role selectByRoleKey(String roleKey) {
        LambdaQueryWrapper<Role> eq = new LambdaQueryWrapper<Role>().eq(Role::getRoleKey, roleKey);
        Role one = this.getOne(eq);
        if (one == null) {
            throw new ServiceException("角色不存在");
        }
        return one;
    }
}

