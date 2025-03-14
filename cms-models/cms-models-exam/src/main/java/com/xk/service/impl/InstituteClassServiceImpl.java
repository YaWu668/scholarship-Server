package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xk.entity.InstituteClass;
import com.xk.mapper.InstituteClassMapper;
import com.xk.service.InstituteClassService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 学院人和学院的关系表(InstituteClass)表服务实现类
 *
 * @author yawu
 * @since 2025-03-14 21:45:05
 */
@RequiredArgsConstructor
@Service("instituteClassService")
public class InstituteClassServiceImpl extends ServiceImpl<InstituteClassMapper, InstituteClass> implements InstituteClassService {

}

