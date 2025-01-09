package com.xk.controller;

import com.cms.common.core.web.domain.Response;
import com.cms.common.log.annotation.Log;
import com.cms.common.log.enums.BusinessType;
import com.xk.domain.dto.AddExamEligibilityDto;
import com.xk.domain.dto.BatchDeleteStudentTeacherDto;
import com.xk.domain.dto.CollegeClassDto;
import com.xk.domain.dto.CreateClassDto;
import com.xk.domain.dto.CreationTimeDto;
import com.xk.domain.dto.ExamEligibilityDto;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.dto.QueryYearDto;
import com.xk.domain.dto.UpdateYearDto;
import com.xk.domain.vo.CollegeClassDetailVo;
import com.xk.domain.vo.CollegeClassVo;
import com.xk.domain.vo.ExamEligibilityVo;
import com.xk.domain.vo.YearTypeVo;
import com.xk.service.CollegeClassService;
import com.xk.service.ExamEligibilityService;
import com.xk.service.QuestionBankService;
import com.xk.service.YearTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin")
public class AdminController {
    /**
     * 班级服务
     */
    private final CollegeClassService collegeClassService;

    /**
     * 年度服务
     */
    private final YearTypeService yearTypeService;

    /**
     * 题库服务
     */
    private final QuestionBankService questionBankService;
    /**
     * 考试资格服务
     */
    private final ExamEligibilityService examEligibilityService;

    /**
     * 创建班级
     */
    @Log(title = "创建班级", businessType = BusinessType.INSERT)
    // 权限格式为：模块:功能:操作
//    @RequiresPermissions("qu:admin:createClass")
    @PostMapping("/createClass")
    public Response createClass(@RequestBody @Valid CreateClassDto createClassDto) {
        return collegeClassService.createClass(createClassDto);
    }

    /**
     * 查询班级列表
     */
    @Log(title = "导出班级", businessType = BusinessType.EXPORT)
    // 权限格式为：模块:功能:操作
//    @RequiresPermissions("qu:admin:exportClass")
    @GetMapping("/exportClass")
    public Response<PageDTO<CollegeClassVo>> exportClass(@Valid  CollegeClassDto collegeClassDto) {
        return Response.success(collegeClassService.exportClass(collegeClassDto));
    }
    /**
     * 创建年度
     */
    @Log(title = "创建年度", businessType = BusinessType.INSERT)
    // 权限格式为：模块:功能:操作
    //    @RequiresPermissions("qu:admin:createYear")
    @PostMapping("/createYear")
    public Response createYear(@RequestBody @Valid CreationTimeDto creationTimeDto) {
        return yearTypeService.createYear(creationTimeDto);
    }

    /**
     * 返回年度列表
     */
    @Log(title = "查询年度", businessType = BusinessType.EXPORT)
    // 权限格式为：模块:功能:操作
    //    @RequiresPermissions("qu:admin:queryYear")
    @GetMapping("/queryYear")
    public Response<PageDTO<YearTypeVo>> queryYear(QueryYearDto queryYearDto) {
        return Response.success(yearTypeService.queryYear(queryYearDto));
    }

    /**
     * 根据id年度修改
     */
    @Log(title = "修改年度", businessType = BusinessType.UPDATE)
    // 权限格式为：模块:功能:操作
    //    @RequiresPermissions("qu:admin:updateYear")
    @PutMapping("/updateYear")
    public Response updateYear( @RequestBody @Valid UpdateYearDto updateYearDto) {
        return yearTypeService.updateYear(updateYearDto);
    }
    /**
     * 根据id删除年度
     * @return
     */
    @Log(title = "删除年度", businessType = BusinessType.DELETE)
    // 权限格式为：模块:功能:操作
    //    @RequiresPermissions("qu:admin:deleteYear")
    @DeleteMapping("/deleteYear/{yearTypeId}")
    @Transactional
    public Response deleteYear(@PathVariable("yearTypeId") Long yearTypeId) {
        return yearTypeService.removeById(yearTypeId)?Response.success("删除成功"):Response.error("删除失败");
    }

    /**
     * 班级批量导入学生和老师
     */
    @Log(title = "班级批量导入学生和老师", businessType = BusinessType.IMPORT)
    @PostMapping("/importTeacherStudent")
    public Response<String> importTeacherStudent(@RequestBody MultipartFile file) {
        String message = collegeClassService.importTeacherStudent(file);
        return Response.success(message);
    }

    /**
     * 批量班级删除学生或者老师
     */
    @Log(title = "批量班级删除学生或者老师", businessType = BusinessType.DELETE)
    @DeleteMapping("/batchDeleteTeacherStudent")
    public Response<Void> batchDeleteTeacherStudent(@Validated BatchDeleteStudentTeacherDto batchDeleteStudentTeacherDto) {
        collegeClassService.batchDeleteTeacherStudent(batchDeleteStudentTeacherDto);
        return Response.success();
    }

    /**
     * 根据班级id返回老师的和学生列表
     */
    @Log(title = "根据班级id返回老师的和学生列表", businessType = BusinessType.OTHER)
    @GetMapping("/queryClassTeacherStudents")
    public Response<CollegeClassDetailVo> queryClassTeacherStudents(@RequestParam @Validated @NotNull(message = "班级id不可为空") Long collegeClassId) {
        return Response.success(collegeClassService.queryClassTeacherStudents(collegeClassId));
    }

    /**
     * 批量导入题库
     */
    @Log(title = "批量导入题库", businessType = BusinessType.IMPORT)
    @PostMapping("/importQuestionBank")
    public Response<Void> importQuestionBank(@RequestBody MultipartFile file) {
        questionBankService.importQuestionBank(file);
        return Response.success();
    }


    /**
     * 获取考试资格列表
     * @param examEligibilityDto
     * @return
     */
    @Log(title = "获取考试资格列表", businessType = BusinessType.OTHER)
    @GetMapping("/getExamEligibilityList")
    public Response<PageDTO<ExamEligibilityVo>> getExamEligibilityList( ExamEligibilityDto examEligibilityDto) {
        return Response.success(examEligibilityService.getExamEligibilityList(examEligibilityDto));
    }

    /**
     * 根据用id和年度id添加考试资格
     * @param addExamEligibilityDto
     * @return
     */
    @Log(title = "用户添加考试资格", businessType = BusinessType.INSERT)
    @PostMapping("/addExamEligibility")
    public Response addExamEligibility(@RequestBody @Valid AddExamEligibilityDto addExamEligibilityDto) {
        return examEligibilityService.addExamEligibility(addExamEligibilityDto);
    }

    /**
     * 考试资格id删除考试资格
     */
    @Log(title = "考试资格id删除考试资格", businessType = BusinessType.DELETE)
    @DeleteMapping("/deleteExamEligibility/{examEligibilityId}")
    public Response deleteExamEligibility(@PathVariable("examEligibilityId") Long examEligibilityId) {
        return examEligibilityService.removeById(examEligibilityId)?Response.success("删除成功"):Response.error("删除失败");
    }
}
