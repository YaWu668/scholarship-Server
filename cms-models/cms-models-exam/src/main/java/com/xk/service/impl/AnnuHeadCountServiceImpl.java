package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xk.entity.AnnuHeadCount;
import com.xk.mapper.AnnuHeadCountMapper;
import com.xk.service.AnnuHeadCountService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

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

