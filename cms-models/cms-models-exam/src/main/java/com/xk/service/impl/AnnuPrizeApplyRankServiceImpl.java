package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xk.entity.AnnuPrizeApplyRank;
import com.xk.mapper.AnnuPrizeApplyRankMapper;
import com.xk.service.AnnuPrizeApplyRankService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * (AnnuPrizeApplyRank)表服务实现类
 *
 * @author yawu
 * @since 2025-03-26 14:51:54
 */
@RequiredArgsConstructor
@Service("annuPrizeApplyRankService")
public class AnnuPrizeApplyRankServiceImpl extends ServiceImpl<AnnuPrizeApplyRankMapper, AnnuPrizeApplyRank> implements AnnuPrizeApplyRankService {

}

