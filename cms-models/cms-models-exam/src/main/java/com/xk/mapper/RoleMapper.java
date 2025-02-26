package com.xk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xk.entity.Role;
import org.apache.ibatis.annotations.Mapper;


/**
 * 角色信息表(Role)表数据库访问层
 *
 * @author yawu
 * @since 2025-02-26 18:41:36
 */
@Mapper
public interface RoleMapper extends BaseMapper<Role> {

}

