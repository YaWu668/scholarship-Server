package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xk.entity.ExamEligibility;
import com.xk.mapper.ExamEligibilityMapper;
import com.xk.service.ExamEligibilityService;
import org.springframework.stereotype.Service;

/**
 * 考试资格表(ExamEligibility)表服务实现类
 *
 * @author YaWu
 * @since 2024-12-14 23:59:12
 */
@Service("examEligibilityService")
public class ExamEligibilityServiceImpl extends ServiceImpl<ExamEligibilityMapper, ExamEligibility> implements ExamEligibilityService {

}

