package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cms.common.core.web.domain.Response;
import com.xk.domain.dto.AddExamEligibilityDto;
import com.xk.domain.dto.ExamEligibilityDto;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.query.PageQuery;
import com.xk.domain.vo.ExamEligibilityVo;
import com.xk.domain.vo.YearTypeVo;
import com.xk.entity.ExamEligibility;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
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

    /**
     * 批量导入年度考试资格
     *
     * @param file 文件
     * @param yearTypeId 年度id
     * @return 提示信息
     */
    String importExamEligibility(MultipartFile file, Long yearTypeId);

    /**
     * 获取批量导入年度考试资格模板
     * @param response
     * @return
     */
    boolean getExamEligibilityTemplate(HttpServletResponse response);


    /**
     * 获取自己的考试资格列表
     * @param pageQuery
     * @return
     */
    PageDTO<YearTypeVo> getMyExamEligibilityList(PageQuery pageQuery);
}

