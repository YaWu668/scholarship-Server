package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xk.entity.StudentClass;
import com.xk.mapper.StudentClassMapper;
import com.xk.service.StudentClassService;
import org.springframework.stereotype.Service;

/**
 * 学生和班级的关联表(StudentClass)表服务实现类
 *
 * @author YaWu
 * @since 2024-12-14 23:57:07
 */
@Service("studentClassService")
public class StudentClassServiceImpl extends ServiceImpl<StudentClassMapper, StudentClass> implements StudentClassService {

}

