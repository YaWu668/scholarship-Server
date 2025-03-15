package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xk.entity.AnnuPrizeApply;
import com.xk.mapper.AnnuPrizeApplyMapper;
import com.xk.service.AnnuPrizeApplyService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 奖学金申请表(AnnuPrizeApply)表服务实现类
 *
 * @author yawu
 * @since 2025-03-15 13:35:48
 */
@RequiredArgsConstructor
@Service("annuPrizeApplyService")
public class AnnuPrizeApplyServiceImpl extends ServiceImpl<AnnuPrizeApplyMapper, AnnuPrizeApply> implements AnnuPrizeApplyService {

}

