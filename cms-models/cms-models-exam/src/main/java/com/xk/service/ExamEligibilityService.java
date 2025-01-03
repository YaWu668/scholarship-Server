package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cms.common.core.web.domain.Response;
import com.xk.domain.dto.AddExamEligibilityDto;
import com.xk.domain.dto.ExamEligibilityDto;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.vo.ExamEligibilityVo;
import com.xk.entity.ExamEligibility;

import javax.validation.Valid;
import java.util.List;


/**
 * 考试资格表(ExamEligibility)表服务接口
 *
 * @author YaWu
 * @since 2024-12-14 23:59:12
 */
public interface ExamEligibilityService extends IService<ExamEligibility> {
    /**
     * 获取考试资格列表
     * @param examEligibilityDto
     * @return
     */
    PageDTO<ExamEligibilityVo> getExamEligibilityList(ExamEligibilityDto examEligibilityDto);

    /**
     * 根据年度id和用户id添加考试资格列表
     * @param addExamEligibilityDto
     * @return
     */
    Response addExamEligibility(@Valid AddExamEligibilityDto addExamEligibilityDto);

    /**
     * 根据年度id和用户id集合添加考试资格
     * @param yearTypeId 年度id
     * @param userNames 学号
     * @return 成功返回true ,反之返回false
     */
    boolean addExamEligibility(Long yearTypeId, List<String> userNames);
}

