package com.xk.controller;

import com.cms.common.core.web.domain.Response;
import com.cms.common.log.annotation.Log;
import com.cms.common.log.enums.BusinessType;
import com.xk.domain.dto.*;
import com.xk.domain.vo.*;
import com.xk.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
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
     * 用户服务
     */
    private final UserService userService;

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
     * todo 需要重写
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
    public Response<CollegeClassDetailVo> queryClassTeacherStudents(@RequestParam(required = false) Long collegeClassId,
                                                                    @RequestParam(required = false) String teacherUserName,
                                                                    @RequestParam(required = false) String teacherNickName,
                                                                    @RequestParam(required = false) Integer teacherPageNum,
                                                                    @RequestParam(required = false) Integer teacherPageSize,
                                                                    @RequestParam(required = false) String studentUserName,
                                                                    @RequestParam(required = false) String studentNickName,
                                                                    @RequestParam(required = false) Integer studentPageNum,
                                                                    @RequestParam(required = false) Integer studentPageSize) {
        return Response.success(collegeClassService.queryClassTeacherStudents(collegeClassId, teacherUserName, teacherNickName,
                teacherPageNum, teacherPageSize, studentUserName, studentNickName, studentPageNum, studentPageSize));
    }

    /**
     * 批量导入题库
     */
    @Log(title = "批量导入题库", businessType = BusinessType.IMPORT)
    @PostMapping("/importQuestionBank")
    public Response<String> importQuestionBank(@RequestBody MultipartFile file) {
        return Response.success(questionBankService.importQuestionBank(file));
    }

    /**
     * 获取批量导入题库的模板
     * @param response
     */
    @GetMapping("/getImportQuestionBankTemplate")
    @Log(title = "获取批量导入题库的模板", businessType = BusinessType.OTHER)
    public Response<?> getImportDisciplinaryTemplate(HttpServletResponse response){
        return questionBankService.getImportQuestionBankTemplate(response)? Response.success("获取成功") : Response.error("获取失败");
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

    /**
     * 批量导入年度考试资格
     */
    @Log(title = "批量导入年度考试资格", businessType = BusinessType.IMPORT)
    @PostMapping("/importExamEligibility")
    public Response<String> importExamEligibility(@RequestBody MultipartFile file, Long yearTypeId) {
        return Response.success(examEligibilityService.importExamEligibility(file, yearTypeId));
    }

    /**
     * 获取批量导入年度考试资格模板
     */
    @Log(title = "获取批量导入年度考试资格模板", businessType = BusinessType.OTHER)
    @GetMapping("/getExamEligibilityTemplate")
    public Response<?> getExamEligibilityTemplate(HttpServletResponse response){
        return examEligibilityService.getExamEligibilityTemplate(response)? Response.success("获取成功") : Response.error("获取失败");
    }

    /**
     * 题库列表查询
     */
    @Log(title = "题库列表查询", businessType = BusinessType.OTHER)
    @GetMapping("/getQuestionBankList")
    public Response<PageDTO<QuestionBankVo>> getQuestionBankList(QuestionBankDto questionBankDto) {
        return Response.success(questionBankService.getQuestionBankList(questionBankDto));
    }

    /**
     * 根据id删除题库的题目
     */
    @Log(title = "题库id删除题库", businessType = BusinessType.DELETE)
    @DeleteMapping("/deleteQuestionBank/{questionBankId}")
    public Response deleteQuestionBank(@PathVariable("questionBankId") Long questionBankId) {
        return questionBankService.removeById(questionBankId)?Response.success():Response.error("删除失败");
    }


    //-------------------

    /**
     * 批量根据用户信息进行绑定角色
     */
    @PostMapping("/importUserBindingRole")
    @Log(title = "批量导入用户信息,并且同时绑定指定角色", businessType = BusinessType.INSERT)
    public Response<?> importUserBindingRole(@RequestPart("file") MultipartFile file,
                                             @RequestPart("rolekey") @NotBlank(message = "角色key不允许为空") String rolekey){
        //批量导入用户信息,并且同时绑定指定角色
        boolean r = userService.importUserBindingRole(file, rolekey);
        return r ? Response.success("导入成功") : Response.error("导入失败");
    }

    /**
     * 批量根据用户信息进行解绑角色
     */
    @DeleteMapping("/importUserUnbindingRole")
    @Log(title = "批量导入用户信息,并且同时解绑指定角色", businessType = BusinessType.DELETE)
    public Response<?> importUserUnbindingRole(@RequestPart("file") MultipartFile file,
                                               @RequestPart("rolekey") @NotBlank(message = "角色key不允许为空") String rolekey){
        //批量导入用户信息,并且同时解绑指定角色
        boolean r = userService.importUserUnbindingRole(file, rolekey);
        return r ? Response.success("解绑成功") : Response.error("解绑失败");
    }

    /**
     * 批量导入用户信息
     */
    @PostMapping("/importUser")
    @Log(title = "批量导入用户信息", businessType = BusinessType.INSERT)
    public Response<?> importUser(@RequestPart("file") MultipartFile file){
        //批量导入用户信息
        boolean r = userService.importUser(file);
        return r ? Response.success("导入成功") : Response.error("导入失败");
    }

    /**
     * 获取Execl文件模板,0获取绑定和解绑模板,1获取导入用户模板
     */
    @GetMapping("/getExeclTemplate")
    public Response<?> getExeclTemplate(@RequestParam("type")
                                        @NotNull(message = "type不允许为空")
                                        @Min(value = 0,message = "type不允许小于0")
                                        @Max(value = 1,message = "type不允许大于1")
                                        Integer type,
                                        HttpServletResponse response){
        //获取Execl文件模板,0获取绑定和解绑模板,1获取导入用户模板
        return userService.getExeclTemplate(type,response) ?Response.success():Response.error("获取失败");
    }


    /**
     * 获取Execl文件模板
     */
    @GetMapping("/getClassExeclTemplate")
    public Response<?> getExeclTemplate(
                                        HttpServletResponse response){
        return userService.getClassExeclTemplate(response) ?Response.success():Response.error("获取失败");
    }
}
