package com.xk.controller;

import com.cms.common.core.web.domain.Response;
import com.cms.common.log.annotation.Log;
import com.cms.common.log.enums.BusinessType;
import com.xk.domain.dto.AnswerSheetDto;
import com.xk.domain.dto.TestPaperDto;
import com.xk.domain.vo.PracticeVO;
import com.xk.domain.vo.TestPaperVo;
import com.xk.service.QuestionBankService;
import com.xk.service.TestPaperService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生的Controller
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/student")
public class StuentController {

    /**
     * 试卷表
     */
    private final TestPaperService testPaperService;

    private final QuestionBankService questionBankService;


    /**
     * 开始考试<br>
     *  学生请求考试api时候会先生成试卷<br>
     *
     * @return
     */
    @GetMapping("/start")
    // 权限格式为：模块:功能:操作
//    @RequiresPermissions("qu:student:start")
    @Log(title = "申请开始考试", businessType = BusinessType.INSERT)
    public Response<TestPaperVo> startTheExamination(){
        return Response.success(testPaperService.startTheExamination());
    }

    /**
     * 提交答题卡
     * @param answerSheetDto
     * @return
     */
    @PostMapping("/submitAnswerSheet")
    //    @RequiresPermissions("qu:student:start")
    @Log(title = "提交答题卡", businessType = BusinessType.UPDATE)
    public Response<Void> submitAnswerSheet(@RequestBody @Validated AnswerSheetDto answerSheetDto) {
        testPaperService.submitAnswerSheet(answerSheetDto);
        return Response.success();
    }

    /**
     * 提交试卷
     * @param testPaperDto
     * @return
     */
    @PostMapping("/submitTestPaper")
    //    @RequiresPermissions("qu:student:start")
    @Log(title = "提交试卷", businessType = BusinessType.UPDATE)
    public Response<Void> submitTestPaper(@RequestBody @Validated TestPaperDto testPaperDto) {
        testPaperService.submitTestPaper(testPaperDto);
        return Response.success();
    }

    /**
     * 获取练习题
     */
    @GetMapping("/getPractice")
    public Response<PracticeVO> getPractice(){
        return Response.success(questionBankService.getPractice());
    }

}
