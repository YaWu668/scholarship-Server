package com.xk.controller;

import com.cms.common.core.web.domain.Response;
import com.cms.common.log.annotation.Log;
import com.cms.common.log.enums.BusinessType;
import com.xk.domain.dto.AnswerSheetDto;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.dto.TestPaperDto;
import com.xk.domain.query.PageQuery;
import com.xk.domain.vo.PracticeVO;
import com.xk.domain.vo.TestPaperVo;
import com.xk.domain.vo.YearTypeVo;
import com.xk.service.ExamEligibilityService;
import com.xk.service.QuestionBankService;
import com.xk.service.TestPaperService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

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
     * 考试资格
     */
    private final ExamEligibilityService examEligibilityService;


    /**
     * 根据传入年度id,进行开始考试<br>
     *  学生请求考试api时候会先生成试卷<br>
     *
     * @return
     */
    @GetMapping("/start")
    // 权限格式为：模块:功能:操作
//    @RequiresPermissions("qu:student:start")
    @Log(title = "申请开始考试", businessType = BusinessType.INSERT)
    public Response<TestPaperVo> startTheExamination(Long yearId){
        if (yearId == null) {
            return Response.error("请选择年度");
        }
        return Response.success(testPaperService.startTheExamination( yearId));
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


    /**
     * 获取学生自己的年度列表
     */
//    @Log(title = "获取考试资格列表", businessType = BusinessType.OTHER)
    @GetMapping("/getStudenYearType")
    public Response<PageDTO<YearTypeVo>> queryYear(PageQuery pageQuery) {
        return Response.success(examEligibilityService.getMyExamEligibilityList(pageQuery));
//        return Response.success(null);
    }
}
