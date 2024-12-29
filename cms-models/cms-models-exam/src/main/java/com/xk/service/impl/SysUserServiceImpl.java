package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cms.system.api.domain.pojo.SysUser;
import com.xk.mapper.SysUserMapper;
import com.xk.service.SysUserService;
import org.springframework.stereotype.Service;

/**
 * 系统用户信息 Service 实现
 *
 * @author 邓志军
 * @date 2024-05-28
 */
@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {

}
