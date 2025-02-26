package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xk.entity.Role;


/**
 * 角色信息表(Role)表服务接口
 *
 * @author yawu
 * @since 2025-02-26 18:41:36
 */
public interface RoleService extends IService<Role> {


    /**
     * 根据角色权限字符串查询角色信息
     * @param roleKey 角色权限字符串
     * @return 角色信息
     */
    Role selectByRoleKey(String roleKey);
}

