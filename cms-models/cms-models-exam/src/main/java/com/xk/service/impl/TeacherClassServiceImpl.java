package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xk.entity.TeacherClass;
import com.xk.mapper.TeacherClassMapper;
import com.xk.service.TeacherClassService;
import org.springframework.stereotype.Service;

/**
 * 老师和班级的关联表(TeacherClass)表服务实现类
 *
 * @author YaWu
 * @since 2024-12-14 23:54:46
 */
@Service("teacherClassService")
public class TeacherClassServiceImpl extends ServiceImpl<TeacherClassMapper, TeacherClass> implements TeacherClassService {

}

