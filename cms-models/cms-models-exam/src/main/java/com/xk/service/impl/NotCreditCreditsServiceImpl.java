package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xk.entity.NotCreditCredits;
import com.xk.mapper.NotCreditCreditsMapper;
import com.xk.service.NotCreditCreditsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 不参与计算学分积课程(NotCreditCredits)表服务实现类
 *
 * @author yawu
 * @since 2025-03-15 13:36:51
 */
@RequiredArgsConstructor
@Service("notCreditCreditsService")
public class NotCreditCreditsServiceImpl extends ServiceImpl<NotCreditCreditsMapper, NotCreditCredits> implements NotCreditCreditsService {

}

