package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xk.domain.dto.AnswerSheetDto;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.dto.TestPaperDetailDto;
import com.xk.domain.dto.TestPaperDto;
import com.xk.domain.dto.TestPaperPageDto;
import com.xk.domain.vo.TestPaperDetailVo;
import com.xk.domain.vo.TestPaperPageVo;
import com.xk.domain.vo.TestPaperVo;
import com.xk.entity.TestPaper;


/**
 * 试卷表(TestPaper)表服务接口
 *
 * @author YaWu
 * @since 2024-12-14 23:54:32
 */
public interface TestPaperService extends IService<TestPaper> {
    /**
     * 开始考试
     * @param yearId
     * @return TestPaperVo
     */
    TestPaperVo startTheExamination(Long yearId);

    /**
     * 提交答题卡
     *
     * @param answerSheetDto
     */
    void submitAnswerSheet(AnswerSheetDto answerSheetDto);

    /**
     * 最后提交试卷
     *
     * @param testPaperDto
     * @return
     */
    void submitTestPaper(TestPaperDto testPaperDto);

    /**
     * 自动提交超时试卷
     */
    void autoSubmitOvertimeTextPaper();

    /**
     * 查询试卷列表
     *
     * @param testPaperPageDto
     * @return
     */
    PageDTO<TestPaperPageVo> getTestPaperPage(TestPaperPageDto testPaperPageDto);

    /**
     * 查询试卷详情
     *
     * @param testPaperDetailDto
     * @return
     */
    TestPaperDetailVo getTestPaperDetail(TestPaperDetailDto testPaperDetailDto);
}

