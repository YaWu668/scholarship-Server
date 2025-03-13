package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cms.common.core.web.domain.Response;
import com.xk.domain.dto.BatchDeleteStudentTeacherDto;
import com.xk.domain.dto.CollegeClassDto;
import com.xk.domain.dto.CreateClassDto;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.vo.CollegeClassDetailVo;
import com.xk.domain.vo.CollegeClassVo;
import com.xk.entity.CollegeClass;
import org.springframework.web.multipart.MultipartFile;


/**
 * 班级表(CollegeClass)表服务接口
 *
 * @author YaWu
 * @since 2024-12-14 23:59:51
 */
public interface CollegeClassService extends IService<CollegeClass> {

    /**
     * 创建班级
     * @param createClassDto
     * @return
     */
    Response createClass(CreateClassDto createClassDto);
    /**
     * 查询班级列表
     */
    PageDTO<CollegeClassVo> exportClass(CollegeClassDto collegeClassDto);

    /**
     * 班级批量导入学生和老师
     * @param file
     */
    String importTeacherStudent(MultipartFile file);

    /**
     * 批量删除学生老师关系
     * @param batchDeleteStudentTeacherDto
     */
    void batchDeleteTeacherStudent(BatchDeleteStudentTeacherDto batchDeleteStudentTeacherDto);

    /**
     * 根据班级id返回老师的和学生列表
     *
     * @param collegeClassId
     * @param teacherUserName
     * @param teacherNickName
     * @param teacherPageNum
     * @param teacherPageSize
     * @param studentUserName
     * @param studentNickName
     * @param studentPageNum
     * @param studentPageSize
     * @return
     */
    CollegeClassDetailVo queryClassTeacherStudents(Long collegeClassId, String teacherUserName, String teacherNickName,
                                                   Integer teacherPageNum, Integer teacherPageSize, String studentUserName,
                                                   String studentNickName, Integer studentPageNum, Integer studentPageSize);
}

