package com.xk.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cms.common.security.utils.SecurityUtils;
import com.cms.system.api.domain.pojo.SysRole;
import com.cms.system.api.domain.pojo.SysUserRole;
import com.xk.entity.AnnuHeadCount;
import com.xk.enums.NodeType;
import com.xk.enums.SysRoleEnum;
import com.xk.mapper.AnnuHeadCountMapper;
import com.xk.pojo.dto.UpdateNodeYearlyNumber;
import com.xk.service.AnnuHeadCountService;
import com.xk.service.SysRoleService;
import com.xk.service.SysUserRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 年度人数表(AnnuHeadCount)表服务实现类
 *
 * @author yawu
 * @since 2025-03-15 13:32:35
 */
@RequiredArgsConstructor
@Service("annuHeadCountService")
public class AnnuHeadCountServiceImpl extends ServiceImpl<AnnuHeadCountMapper, AnnuHeadCount> implements AnnuHeadCountService {

}

