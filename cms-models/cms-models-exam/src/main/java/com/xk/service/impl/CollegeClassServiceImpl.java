package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xk.entity.CollegeClass;
import com.xk.mapper.CollegeClassMapper;
import com.xk.service.CollegeClassService;
import org.springframework.stereotype.Service;

/**
 * 班级表(CollegeClass)表服务实现类
 *
 * @author YaWu
 * @since 2024-12-14 23:59:51
 */
@Service("collegeClassService")
public class CollegeClassServiceImpl extends ServiceImpl<CollegeClassMapper, CollegeClass> implements CollegeClassService {

}

