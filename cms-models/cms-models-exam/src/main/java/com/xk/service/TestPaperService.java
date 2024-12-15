package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cms.common.core.web.domain.Response;
import com.xk.domain.dto.TestPaperingDto;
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
    Response<TestPaperingDto> startTheExamination();
}

