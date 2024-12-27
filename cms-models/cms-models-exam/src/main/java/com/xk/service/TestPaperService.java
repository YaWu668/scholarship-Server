package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xk.domain.dto.AnswerSheetDto;
import com.xk.domain.vo.TestPaperingVo;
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
     * @return
     */
    TestPaperingVo startTheExamination();

    /**
     * 提交答题卡
     *
     * @param answerSheetDto
     */
    void submitAnswerSheet(AnswerSheetDto answerSheetDto);
}

