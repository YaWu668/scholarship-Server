package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xk.entity.AnnuPrize;
import com.xk.mapper.AnnuPrizeMapper;
import com.xk.service.AnnuPrizeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 评奖年度表(AnnuPrize)表服务实现类
 *
 * @author yawu
 * @since 2025-03-15 13:34:39
 */
@RequiredArgsConstructor
@Service("annuPrizeService")
public class AnnuPrizeServiceImpl extends ServiceImpl<AnnuPrizeMapper, AnnuPrize> implements AnnuPrizeService {

}

