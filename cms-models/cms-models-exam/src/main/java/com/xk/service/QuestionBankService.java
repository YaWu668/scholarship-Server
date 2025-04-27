package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.dto.QuestionBankDto;
import com.xk.domain.vo.PracticeVO;
import com.xk.domain.vo.QuestionBankVo;
import com.xk.entity.QuestionBank;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;


/**
 * 题库表(QuestionBank)表服务接口
 *
 * @author YaWu
 * @since 2024-12-14 23:58:07
 */
public interface QuestionBankService extends IService<QuestionBank> {
    /**
     * 根据题目类型和数量随机获取题目
     *
     * @param questionType 题目类型 (1: 单选题, 2: 多选题, 3: 判断题)
     * @param limit 获取题目数量
     * @return 随机题目列表
     */
   List<QuestionBank> getRandomQuestions(Long questionType, Long limit);

    /**
     * 批量导入题库
     * @param file
     * @return 返回导入结果
     */
    String importQuestionBank(MultipartFile file);

    /**
     * 获取批量导入题库模板
     * @param response
     * @return
     */
    boolean getImportQuestionBankTemplate(HttpServletResponse response);

    /**
     * 获取练习题
     * @return
     */
    PracticeVO getPractice();
    /**
     * 获取题库列表
     * @param questionBankDto
     * @return
     */
    PageDTO<QuestionBankVo> getQuestionBankList(QuestionBankDto questionBankDto);
}

