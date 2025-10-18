package com.xk.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cms.common.core.exception.ServiceException;
import com.cms.common.security.utils.SecurityUtils;
import com.cms.system.api.domain.pojo.SysRole;
import com.cms.system.api.domain.pojo.SysUserRole;
import com.xk.config.ExamNacosConfig;
import com.xk.domain.dto.*;
import com.xk.domain.vo.AnswerSheetDetailVo;
import com.xk.domain.vo.TestPaperDetailVo;
import com.xk.domain.vo.TestPaperPageVo;
import com.xk.domain.vo.TestPaperVo;
import com.xk.entity.*;
import com.xk.enums.QuestionTypeEnum;
import com.xk.enums.RoleEnum;
import com.xk.enums.TestPaperIsPassEnum;
import com.xk.mapper.TestPaperMapper;
import com.xk.service.*;
import com.xk.utils.BeanCopyUtils;
import com.xk.utils.CalcUtil;
import com.xk.utils.TaskContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 试卷表(TestPaper)表服务实现类
 *
 * @author YaWu
 * @since 2024-12-14 23:54:32
 */
@Service("testPaperService")
@RequiredArgsConstructor
public class TestPaperServiceImpl extends ServiceImpl<TestPaperMapper, TestPaper> implements TestPaperService {
    /**
     * 考试资格表
     */
    private final ExamEligibilityService examEligibilityService;
    /**
     * 年度类型表
     */
    private final YearTypeService yearTypeService;
    /**
     * 考试配置
     */
    private final ExamNacosConfig  examNacosConfig;
    /**
     * 题库
     */
    private final QuestionBankService questionBankService;
    /**
     * 答题卡
     */
    private final AnswerSheetService answerSheetService;

    /**
     *用户的服务
     */
    private final UserService userService;

    /**
     * 角色服务
     */
    private final SysRoleService sysRoleService;

    /**
     * 用户角色对照服务
     */
    private final SysUserRoleService sysUserRoleService;

    /**
     * 老师班级对照服务
     */
    private final TeacherClassService teacherClassService;

    /**
     * 学生班级对照服务
     */
    private final StudentClassService studentClassService;


    @Override
    @Transactional
    public TestPaperVo startTheExamination(Long yearId) {
        // 1.获取用户的考试资格的年度id
        List<ExamEligibility> userYearTypeList = getUserYearTypeId(); //为null和元素为0则抛出异常
        //2.验证用户是否具备指定年度的考试资格以及当前时间是否在考试时间范围内。
        validateExamQualificationAndTime(userYearTypeList, yearId);
        //3.判断当前年度id是否已经考试过
        if (!checkUserYearListIdExamTime(yearId)) {
            YearType byId = yearTypeService.getById(yearId);
            throw new ServiceException("当前年度:" + byId.getYearTypeName() + "已经考试过,请选择其他年度考试",400);
        }
        //4.根据配置信息,生成试卷,并且返回试卷信息
        return generateTestPaper(yearId);
    }

    /**
     * 判断传入年度id,当前用户是否拥有该年度的考试资格和判断传入年度id,当前时间是否在考试时间内
     * @param userYearTypeList 当前用户拥有的考试资格
     * @param yearId 传入年度id
     */
    private void  validateExamQualificationAndTime(List<ExamEligibility> userYearTypeList, Long yearId) {
        //1.获取当前时间
        Long currentTime = System.currentTimeMillis();
        List<Long> userYearTypeIds=userYearTypeList.stream().map(ExamEligibility::getYearTypeId).distinct().distinct().collect(Collectors.toList());
        //2,判断传入年度id,当前用户是否拥有 userYearTypeId是用户拥有的年度id,yearId是传入的id,进行比较是否正常
        if(userYearTypeIds == null || userYearTypeIds.size() == 0){
            throw new ServiceException("当前用户没有任何考试资格",400);
        }
        if (!userYearTypeIds.contains(yearId)){
            throw new ServiceException("用户不具有该年度的考试资格", 400);
        }
        //3.判断当前时间是否在考试时间内
        YearType yearType = yearTypeService.getById(yearId);
        if (yearType == null ){
            throw new ServiceException("年度Id:"+yearId+"不存在;\n但是用户存在年度id的考试资格,当前你的考试资格为脏数据",400);
        }
        if(!isExamTime(yearType,currentTime)){
            throw new ServiceException("当前时间不在考试时间内",400);
        }
    }

//    private void checkExamCondition(Long yearId, List<Long> userYearTypeId) {
//        if (yearId == null) {
//            throw new ServiceException("请选择考试年度", 400);
//        }
//
//        if (!userYearTypeId.contains(yearId)) {
//            throw new ServiceException("您无权参加该年度考试", 403);
//        }
//
//        // 获取年度配置
//        YearType yearType = yearTypeService.getById(yearId);
//        if (yearType == null) {
//            throw new ServiceException("无效的考试年度配置", 400);
//        }
//
//        //年度逻辑存在性检查
//        if (yearType.getDelFlag().equals("1")) {
//            throw new ServiceException(yearType.getYearTypeName() + "该年度已经删除", 400);
//        }
//
//        // 时间有效性检查
//        if (!yearType.isCurrentTimeWithinRange()) {
//            throw new ServiceException("当前年度:" +yearType.getYearTypeName() + "不在可考时间段内", 400);
//        }
//
//        // 是否已考过检查
//        if (!hasTakenExam(yearId)) {
//            throw new ServiceException("当前年度:" + yearType.getYearTypeName() + "已经考试过,请选择其他年度考试", 400);
//        }
//    }

    @Override
    @Transactional
    public void submitAnswerSheet(AnswerSheetDto answerSheetDto) {
        TestPaper testPaper = this.getById(answerSheetDto.getTestPaperId());
        if (testPaper == null) {
            throw new ServiceException("试卷不存在，无法提交答题卡", 400);
        }
        // 考试结束之后不允许提交答题卡（允许延迟5秒钟，以防网络延迟）
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.SECOND, -5);
        if (calendar.getTime().after(testPaper.getEndTime())) {
            throw new ServiceException("考试已结束，无法提交答题卡", 400);
        }
        // 检查学生答案合规
        checkAnswer(answerSheetDto);
        // 检查当前答卷是否属于当前用户
        if (!testPaper.getUserId().equals(SecurityUtils.getUserId())) {
            throw new ServiceException("试卷不属于当前用户，无法提交答题卡", 400);
        }
        // 更新答题卡答案
        answerSheetService.updateById(new AnswerSheet()
                .setAnswerSheetId(answerSheetDto.getAnswerSheetId())
                .setStudentAnswer(answerSheetDto.getStudentAnswer()));
    }

    @Override
    @Transactional
    public void submitTestPaper(TestPaperDto testPaperDto) {
        TestPaper testPaper = this.getById(testPaperDto.getTestPaperId());
        if (testPaper == null) {
            throw new ServiceException("试卷不存在，无法提交试卷", 400);
        }
        // 检查当前答卷是否属于当前用户
        if (!TaskContext.isTaskContext() && !testPaper.getUserId().equals(SecurityUtils.getUserId())) {
            throw new ServiceException("试卷不属于当前用户，无法提交试卷", 400);
        }
        // 考试结束之后不允许提交试卷，但是允许延迟1分钟（但是自动交卷的定时任务任何时间都允许交卷）
        Calendar calendar = Calendar.getInstance(); // 获取当前时间
        calendar.add(Calendar.MINUTE, -1); // 减去1分钟
        if (!TaskContext.isTaskContext() && calendar.getTime().after(testPaper.getEndTime())) {
            throw new ServiceException("考试已结束，无法提交试卷", 400);
        }
        // 不可重复交卷
        if (testPaper.getEndSubmitTime() != null) {
            throw new ServiceException("请勿重复交卷", 400);
        }

        // 查询答题卡
        List<AnswerSheet> answerSheets = selectAnswerSheetsOfTestPaper(testPaper.getAnswerSheetIds());
        if (CollUtil.isEmpty(answerSheets)) {
            throw new ServiceException("答题卡为空", 400);
        }

//        // 计算单题得分
//        Long totalPoints = examNacosConfig.getTotalPoints();// 总分
//        Long passTotal = examNacosConfig.getPassTotal(); // 通过分数
//        Map<Long, Long> scorePersentage = examNacosConfig.getConfig(); // 题目类型分数占比
//        Map<Long, Long> typeNums = examNacosConfig.getTypeNums(); // 题目类型题数
//        Map<Long, Double> typeSingleScoreMap = new HashMap<>(); // 每种类型题目的单题分数
//        for (Map.Entry<Long, Long> entry : typeNums.entrySet()) {
//            // 计算每种类型题目的单题分数：单题得分 = (试卷总分 * 题目类型分数占比) / 题目类型题数
//            Double singleScore = (totalPoints * scorePersentage.get(entry.getKey()) / 100D) / entry.getValue();
//            typeSingleScoreMap.put(entry.getKey(), singleScore);
//        }
//
//        // 汇总答题卡得分
//        Double finalScoreTotal = 0D;
//        for (AnswerSheet answerSheet : answerSheets) {
//            if (StrUtil.equals(answerSheet.getStudentAnswer(), answerSheet.getCorrect())) {
//                finalScoreTotal += typeSingleScoreMap.get(answerSheet.getQuestionType());
//            }
//        }
//
//        // 更新试卷表
//        // 是否合格 = 得分 >= 通过分数百分比 * 试卷总分
//        boolean isPass = finalScoreTotal >= (passTotal * totalPoints / 100D);

        // 获取配置参数
        Long totalPoints = examNacosConfig.getTotalPoints(); // 总分
        Long passTotal = examNacosConfig.getPassTotal(); // 通过分数百分比
        Map<Long, Long> scorePercentage = examNacosConfig.getConfig(); // 题目类型分数占比
        Map<Long, Long> typeNums = examNacosConfig.getTypeNums(); // 题目类型题数

        // 计算每种类型题目的单题分数
        Map<Long, BigDecimal> typeSingleScoreMap = new HashMap<>();
        for (Map.Entry<Long, Long> entry : typeNums.entrySet()) {
            Long questionType = entry.getKey();
            Long typeNum = entry.getValue();
            Long percentage = scorePercentage.get(questionType);
            String expression = totalPoints + "*" + percentage + "%/" + typeNum;
            BigDecimal singleScore = CalcUtil.evalRound(expression, 2);
            typeSingleScoreMap.put(questionType, singleScore);
        }

        // 汇总答题卡得分
        BigDecimal finalScoreTotal = BigDecimal.ZERO;
        for (AnswerSheet answerSheet : answerSheets) {
            if (StrUtil.equals(answerSheet.getStudentAnswer(), answerSheet.getCorrect())) {
                BigDecimal score = typeSingleScoreMap.get(answerSheet.getQuestionType());
                finalScoreTotal = finalScoreTotal.add(score);
            }
        }
        // 总得分四舍五入保留两位小数
        finalScoreTotal = finalScoreTotal.setScale(2, RoundingMode.HALF_UP);

        // 计算及格线（总分 * 通过百分比%）
        String passExpression = passTotal + "%*" + totalPoints;
        BigDecimal passScore = CalcUtil.evalRound(passExpression, 2);
        boolean isPass = finalScoreTotal.compareTo(passScore) >= 0;

        testPaper.setTotalPoints(finalScoreTotal.doubleValue())
                .setIsPass(isPass ? TestPaperIsPassEnum.PASS.getValue() : TestPaperIsPassEnum.NOT_PASS.getValue())
                .setEndSubmitTime(new Date())
                .setCreateTime(null)
                .setUpdateBy(TaskContext.isTaskContext() ? "定时任务" : null)
                .setUpdateTime(null);

        this.updateById(testPaper);
    }

    @Override
    @Transactional
    public void autoSubmitOvertimeTextPaper() {
        // 找到24小时内未交卷，且已超过结束时间10分钟的试卷
        Calendar beginTimeAfter = Calendar.getInstance();
        beginTimeAfter.add(Calendar.HOUR, -24);
        Calendar endTimeBefore = Calendar.getInstance();
        endTimeBefore.add(Calendar.MINUTE, -10);
        List<TestPaper> testPapers = this.list(new LambdaQueryWrapper<TestPaper>()
                .isNull(TestPaper::getEndSubmitTime)
                .ge(TestPaper::getBeginTime, beginTimeAfter)
                .lt(TestPaper::getEndTime, endTimeBefore)
                .select(TestPaper::getTestPaperId));
        // 轮训交卷
        for (TestPaper testPaper : testPapers) {
            this.submitTestPaper(new TestPaperDto().setTestPaperId(testPaper.getTestPaperId()));
        }
    }

    @Override
    public PageDTO<TestPaperPageVo> getTestPaperPage(TestPaperPageDto testPaperPageDto) {
        // 查询登录用户拥有的角色
        List<SysRole> sysRoles = this.selectUserRoles();
        // 分角色查询试卷
        PageDTO<TestPaperPageVo> page;
        if (RoleEnum.ADMIN.getRole() == testPaperPageDto.getRole() && hasRole(sysRoles, RoleEnum.ADMIN)) {
            page = selectAdminTestPaperPage(testPaperPageDto);
        } else if (RoleEnum.TEACHER.getRole() == testPaperPageDto.getRole() && hasRole(sysRoles, RoleEnum.TEACHER)) {
            page = selectTeacherTestPaperPage(testPaperPageDto);
        } else if (RoleEnum.STUDNET.getRole() == testPaperPageDto.getRole() && hasRole(sysRoles, RoleEnum.STUDNET)) {
            page = selectStudentTestPaperPage(testPaperPageDto);
        } else {
            throw new ServiceException("无查阅试卷权限", 400);
        }
        return page;
    }

    @Override
    public TestPaperDetailVo getTestPaperDetail(TestPaperDetailDto testPaperDetailDto) {
        // 查询试卷
        TestPaper testPaper = this.getById(testPaperDetailDto.getTestPaperId());
        if (testPaper == null) {
            throw new ServiceException("试卷不存在", 400);
        }
        if (-1L == testPaper.getIsPass()) {
            throw new ServiceException("考试尚未结束", 400);
        }
        if (testPaper.getBeginTime() == null || testPaper.getEndTime() == null) {
            throw new ServiceException("考试起止时间为空", 400);
        }
        // 查询年度
        YearType yearType = yearTypeService.getById(testPaper.getYearTypeId());
        if (yearType == null) {
            throw new ServiceException("考试年度不存在", 400);
        }
        // 校验查看试卷详情角色
        checkPaperDetailRole(testPaperDetailDto.getRole(), testPaper);

        TestPaperDetailVo testPaperDetailVo = BeanCopyUtils.copyBean(testPaper, TestPaperDetailVo.class);
        testPaperDetailVo.setYearTypeName(yearType.getYearTypeName());
        testPaperDetailVo.setDuration(DateUtil.between(testPaper.getBeginTime(), testPaper.getEndTime(), DateUnit.MINUTE));
        // 设置各类题目数量
        setQuestionTypeNum(testPaperDetailVo, testPaper);
        // 设置各类题目分数占比
        setQuestionTypePointPercent(testPaperDetailVo, testPaper);
        // 查询并设置答题卡
        setAnswerSheets(testPaperDetailVo, testPaper);
        return testPaperDetailVo;
    }

    /**
     * 查询并设置答题卡
     * @param testPaperDetailVo
     * @param testPaper
     */
    private void setAnswerSheets(TestPaperDetailVo testPaperDetailVo, TestPaper testPaper) {
        List<AnswerSheet> answerSheets = this.selectAnswerSheetsOfTestPaper(testPaper.getAnswerSheetIds());
        if (CollUtil.isEmpty(answerSheets)) {
            throw new ServiceException("答题卡为空", 400);
        }
        for (AnswerSheet answerSheet : answerSheets) {
            AnswerSheetDetailVo answerSheetDetailVo = BeanCopyUtils.copyBean(answerSheet, AnswerSheetDetailVo.class);
            answerSheetDetailVo.setAnswerRight(StrUtil.equals(answerSheet.getCorrect(), answerSheet.getStudentAnswer()));
            parseJsonFields(answerSheet, answerSheetDetailVo);
            if (QuestionTypeEnum.SINGLE.getValue() == answerSheet.getQuestionType()) {
                testPaperDetailVo.getSingleChoice().add(answerSheetDetailVo);
            } else if (QuestionTypeEnum.MULTIPLE.getValue() == answerSheet.getQuestionType()) {
                testPaperDetailVo.getMultipleChoice().add(answerSheetDetailVo);
            } else if (QuestionTypeEnum.IF_QUESTION.getValue() == answerSheet.getQuestionType()) {
                testPaperDetailVo.getIfQuestions().add(answerSheetDetailVo);
            } else {
                throw new ServiceException("答题卡问题类型不存在", 400);
            }
        }
    }

    /**
     * 解析json字段
     * @param answerSheet 答题卡
     * @param answerSheetDetailVo 答题卡详情
     */
    private void parseJsonFields(AnswerSheet answerSheet, AnswerSheetDetailVo answerSheetDetailVo) {
        // 解析题目选项
        if (StrUtil.isNotBlank(answerSheet.getArrOptions())) {
            JSONArray arrOptions = JSONUtil.parseArray(answerSheet.getArrOptions());
            Map<String, String> options = new HashMap<>();
            for (int i = 0; i < arrOptions.size(); i++) {
                // 答案选项格式为 A.选项1，所以按.分割，取第一个和第二个
                List<String> split = StrUtil.split(arrOptions.getStr(i), ".");
                options.put(StrUtil.trim(split.get(0)), StrUtil.trim(split.get(1)));
            }
            answerSheetDetailVo.setArrOptions(options);
        }
        // 解析学生答案
        if (StrUtil.isNotBlank(answerSheet.getStudentAnswer())) {
            JSONArray studentAnswer = JSONUtil.parseArray(answerSheet.getStudentAnswer());
            int[] studentAnswerArr = new int[studentAnswer.size()];
            for (int i = 0; i < studentAnswer.size(); i++) {
                studentAnswerArr[i] = studentAnswer.getInt(i);
            }
            answerSheetDetailVo.setStudentAnswer(studentAnswerArr);
        }
        // 解析正确答案
        if (StrUtil.isNotBlank(answerSheet.getCorrect())) {
            JSONArray correct = JSONUtil.parseArray(answerSheet.getCorrect());
            int[] correctArr = new int[correct.size()];
            for (int i = 0; i < correct.size(); i++) {
                correctArr[i] = correct.getInt(i);
            }
            answerSheetDetailVo.setCorrect(correctArr);
        }
    }

    /**
     * 查询试卷中的答题卡集合
     * @param answerSheetIds
     * @return
     */
    @SuppressWarnings("unchecked")
    private List<AnswerSheet> selectAnswerSheetsOfTestPaper(String answerSheetIds) {
        JSONObject jsonObject = JSONUtil.parseObj(answerSheetIds);
        List<String> ids = new ArrayList<>();
        CollUtil.addAll(ids, (List<String>) jsonObject.get("singleChoice"));
        CollUtil.addAll(ids, (List<String>) jsonObject.get("multipleChoice"));
        CollUtil.addAll(ids, (List<String>) jsonObject.get("ifQuestions"));
        List<AnswerSheet> answerSheets = new ArrayList<>();
        for (List<String> splitList : CollUtil.split(ids, 100)) {
            // 分批查询，避免单次查询条件过多
            CollUtil.addAll(answerSheets, answerSheetService.listByIds(splitList));
        }
        return answerSheets;
    }

    /**
     * 设置各类题目分数占比
     * @param testPaperDetailVo
     * @param testPaper
     */
    private void setQuestionTypePointPercent(TestPaperDetailVo testPaperDetailVo, TestPaper testPaper) {
        JSONArray confiArr = JSONUtil.parseArray(testPaper.getConfig());
        for (int i = 0; i < confiArr.size(); i++) {
            JSONObject configObj = confiArr.getJSONObject(i);
            if (configObj.containsKey(StrUtil.toString(QuestionTypeEnum.SINGLE.getValue()))) {
                testPaperDetailVo.setSingleChoicePointPercent(configObj.getLong(StrUtil.toString(QuestionTypeEnum.SINGLE.getValue())));
            } else if (configObj.containsKey(StrUtil.toString(QuestionTypeEnum.MULTIPLE.getValue()))) {
                testPaperDetailVo.setMultipleChoicePointPercent(configObj.getLong(StrUtil.toString(QuestionTypeEnum.MULTIPLE.getValue())));
            } else if (configObj.containsKey(StrUtil.toString(QuestionTypeEnum.IF_QUESTION.getValue()))) {
                testPaperDetailVo.setIfQuestionPointPercent(configObj.getLong(StrUtil.toString(QuestionTypeEnum.IF_QUESTION.getValue())));
            } else {
                throw new ServiceException("试卷问题数量类型不存在", 400);
            }
        }
    }

    /**
     * 设置各类题目数量
     * @param testPaperDetailVo
     * @param testPaper
     */
    private void setQuestionTypeNum(TestPaperDetailVo testPaperDetailVo, TestPaper testPaper) {
        JSONArray typeNumArr = JSONUtil.parseArray(testPaper.getTypeNums());
        for (int i = 0; i < typeNumArr.size(); i++) {
            JSONObject typeNumObj = typeNumArr.getJSONObject(i);
            if (typeNumObj.containsKey(StrUtil.toString(QuestionTypeEnum.SINGLE.getValue()))) {
                testPaperDetailVo.setSingleChoiceNum(typeNumObj.getLong(StrUtil.toString(QuestionTypeEnum.SINGLE.getValue())));
            } else if (typeNumObj.containsKey(StrUtil.toString(QuestionTypeEnum.MULTIPLE.getValue()))) {
                testPaperDetailVo.setMultipleChoiceNum(typeNumObj.getLong(StrUtil.toString(QuestionTypeEnum.MULTIPLE.getValue())));
            } else if (typeNumObj.containsKey(StrUtil.toString(QuestionTypeEnum.IF_QUESTION.getValue()))) {
                testPaperDetailVo.setIfQuestionNum(typeNumObj.getLong(StrUtil.toString(QuestionTypeEnum.IF_QUESTION.getValue())));
            } else {
                throw new ServiceException("试卷问题数量类型不存在", 400);
            }
        }
    }

    /**
     * 校验查看试卷详情角色
     * @param role
     * @param testPaper
     */
    private void checkPaperDetailRole(Integer role, TestPaper testPaper) {
        // 校验用户是否拥有权限
        List<SysRole> sysRoles = this.selectUserRoles();
        if (!RoleEnum.isRoleExists(role)
                || (RoleEnum.ADMIN.getRole() == role && !hasRole(sysRoles, RoleEnum.ADMIN))
                || (RoleEnum.TEACHER.getRole() == role && !hasRole(sysRoles, RoleEnum.TEACHER))
                || (RoleEnum.STUDNET.getRole() == role && !hasRole(sysRoles, RoleEnum.STUDNET))) {
            throw new ServiceException("无查阅试卷详情权限", 400);
        }
        // 校验用户权限是否能查看当前试卷
        if (RoleEnum.STUDNET.getRole() == role
                && (SecurityUtils.getUserId() == null || !SecurityUtils.getUserId().equals(testPaper.getUserId()))) {
            throw new ServiceException("学生不允许查看他人的试卷", 400);
        }
        if (RoleEnum.TEACHER.getRole() == role) {
            List<Long> studentIds = selectStudentIdsOfTeacher(SecurityUtils.getUserId());
            if (!CollUtil.contains(studentIds, testPaper.getUserId())) {
                throw new ServiceException("老师不允许查看不属于自己班级的学生的试卷", 400);
            }
        }
    }

    /**
     * 查询管理员试卷
     * @param testPaperPageDto
     * @return
     */
    private PageDTO<TestPaperPageVo> selectAdminTestPaperPage(TestPaperPageDto testPaperPageDto) {
        // 管理员查所有的试卷，无条件
        return selectTestPaperPage(new LambdaQueryWrapper<>(), testPaperPageDto);
    }

    /**
     * 查询老师试卷
     * @param testPaperPageDto
     * @return
     */
    private PageDTO<TestPaperPageVo> selectTeacherTestPaperPage(TestPaperPageDto testPaperPageDto) {
        // 老师能看自己班级的所有学生的试卷，先查学生，再查试卷
        LambdaQueryWrapper<TestPaper> wrapper = new LambdaQueryWrapper<>();
        List<Long> studentIds = selectStudentIdsOfTeacher(SecurityUtils.getUserId());
        if (CollUtil.isNotEmpty(studentIds)) {
            wrapper.in(TestPaper::getUserId, studentIds);
            return selectTestPaperPage(wrapper, testPaperPageDto);
        }
        return PageDTO.empty(new Page<>());
    }

    /**
     * 查询老师所有班上的所有学生的userId
     * @param teacherUserId
     * @return
     */
    private List<Long> selectStudentIdsOfTeacher(Long teacherUserId) {
        LambdaQueryWrapper<TeacherClass> teacherWrapper = new LambdaQueryWrapper<>();
        teacherWrapper.eq(TeacherClass::getUserId, teacherUserId);
        List<TeacherClass> teacherClasses = teacherClassService.list(teacherWrapper);
        if (CollUtil.isNotEmpty(teacherClasses)) {
            List<Long> classIds = teacherClasses.stream().map(TeacherClass::getCollegeClassId).collect(Collectors.toList());
            LambdaQueryWrapper<StudentClass> studentWrapper = new LambdaQueryWrapper<>();
            studentWrapper.in(StudentClass::getCollegeClassId, classIds);
            List<StudentClass> studentClasses = studentClassService.list(studentWrapper);
            if (CollUtil.isNotEmpty(studentClasses)) {
                return studentClasses.stream().map(StudentClass::getUserId).collect(Collectors.toList());
            }
        }
        return new ArrayList<>();
    }

    /**
     * 查询学生试卷
     * @param testPaperPageDto
     * @return
     */
    private PageDTO<TestPaperPageVo> selectStudentTestPaperPage(TestPaperPageDto testPaperPageDto) {
        // 学生只能看自己的试卷，用当前userId查询
        LambdaQueryWrapper<TestPaper> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TestPaper::getUserId, SecurityUtils.getUserId());
        return selectTestPaperPage(wrapper, testPaperPageDto);
    }

    /**
     * 查询试卷
     * @param wrapper
     * @param testPaperPageDto
     * @return
     */
    private PageDTO<TestPaperPageVo> selectTestPaperPage(LambdaQueryWrapper<TestPaper> wrapper, TestPaperPageDto testPaperPageDto) {
        // 带入页面入参查询条件查询
        if (testPaperPageDto.getYearTypeId() != null) {
            wrapper.eq(TestPaper::getYearTypeId, testPaperPageDto.getYearTypeId());
        }
        if (StrUtil.isNotBlank(testPaperPageDto.getNickName())) {
            wrapper.like(TestPaper::getNickName, "%" + testPaperPageDto.getNickName() + "%");
        }
        if (StrUtil.isNotBlank(testPaperPageDto.getUserName())) {
            wrapper.like(TestPaper::getUserName, "%" + testPaperPageDto.getUserName() + "%");
        }
        if (testPaperPageDto.getIsPass() != null) {
            wrapper.eq(TestPaper::getIsPass, testPaperPageDto.getIsPass());
        }
        wrapper.ne(TestPaper::getIsPass, -1);
        Page<TestPaper> page = testPaperPageDto.toMpPageDefaultSortByCreateTimeDesc();
        this.page(page, wrapper);
        if (CollUtil.isNotEmpty(page.getRecords())) {
            // 设置年名称
            Set<Long> yearIds = page.getRecords().stream().map(TestPaper::getYearTypeId).collect(Collectors.toSet());
            List<YearType> yearTypes = yearTypeService.listByIds(yearIds);
            return PageDTO.of(page, e -> {
                TestPaperPageVo vo = BeanCopyUtils.copyBean(e, TestPaperPageVo.class);
                yearTypes.stream()
                        .filter(y -> y.getYearTypeId().equals(vo.getYearTypeId()))
                        .findFirst()
                        .ifPresent(y -> vo.setYearTypeName(y.getYearTypeName()));
                return vo;
            });
        } else {
            return PageDTO.of(page, TestPaperPageVo.class);
        }
    }

    /**
     * 检查学生答案格式是否正确
     * @param answerSheetDto
     * @return
     */
    private void checkAnswer(AnswerSheetDto answerSheetDto) {
        AnswerSheet answerSheet = answerSheetService.getById(answerSheetDto.getAnswerSheetId());
        if (answerSheet == null) {
            throw new ServiceException("答题卡不存在", 400);
        }
        if (SecurityUtils.getUserId() == null || !SecurityUtils.getUserId().equals(answerSheet.getUserId())) {
            throw new ServiceException("答题卡不属于当前用户", 400);
        }
        Long questionType = answerSheet.getQuestionType();
        // 问题类型的校验
        if (QuestionTypeEnum.SINGLE.getValue() != questionType
                && QuestionTypeEnum.MULTIPLE.getValue() != questionType
                && QuestionTypeEnum.IF_QUESTION.getValue() != questionType) {
            throw new ServiceException("非法的问题类型" + questionType, 400);
        }
        // 答案数量的校验
        JSONArray answerArr = parseAnswerArr(answerSheetDto.getStudentAnswer());
        if (QuestionTypeEnum.SINGLE.getValue() == questionType && (answerArr == null || answerArr.size() != 1)) {
            throw new ServiceException("单选题只能选择一个选项", 400);
        }
        if (QuestionTypeEnum.MULTIPLE.getValue() == questionType && (answerArr == null || answerArr.size() <= 0)) {
            throw new ServiceException("多选题请至少选择一个选项", 400);
        }
        if (QuestionTypeEnum.IF_QUESTION.getValue() == questionType && (answerArr == null || answerArr.size() != 1)) {
            throw new ServiceException("判断题答案值能为“是”或“否”", 400);
        }
        // 答案选项必须在可选范围内
        if (QuestionTypeEnum.IF_QUESTION.getValue() == questionType
                && !StrUtil.equals(answerArr.getStr(0), "0")
                && !StrUtil.equals(answerArr.getStr(0), "1")) {
            throw new ServiceException("判断题答案值能为“是”或“否”", 400);
        }
        if (QuestionTypeEnum.SINGLE.getValue() == questionType || QuestionTypeEnum.MULTIPLE.getValue() == questionType) {
            // 根据可选项的数量判断，比如4个选项，那答案只能是0,1,2,3
            JSONArray optionArr = parseAnswerArr(answerSheet.getArrOptions());
            for (int i = 0; i < answerArr.size(); i++) {
                boolean ok = false;
                for (int j = 0; j < optionArr.size(); j++) {
                    if (StrUtil.equals(j + "", answerArr.getStr(i))) {
                        ok = true;
                    }
                }
                if (!ok) {
                    throw new ServiceException("选择的答案不在可选范围内", 400);
                }
            }
        }
    }

    /**
     * 解析问题数组
     * @param answerJson
     * @return
     */
    private JSONArray parseAnswerArr(String answerJson) {
        try {
            return JSONUtil.parseArray(answerJson);
        } catch (Exception e) {
            throw new ServiceException("学生答案格式非法，选择题必须为json数组", 400);
        }
    }


    /**
     * 判断是否有这个角色
     * @param sysRoles
     * @param userRole
     * @return
     */
    private boolean hasRole(List<SysRole> sysRoles, RoleEnum userRole) {
        if (CollUtil.isNotEmpty(sysRoles)) {
            for (SysRole sysRole : sysRoles) {
                if (ArrayUtil.contains(userRole.getRoleKeys(), sysRole.getRoleKey())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 查询当前登录用户拥有的角色列表
     * @return
     */
    private List<SysRole> selectUserRoles() {
        LambdaQueryWrapper<SysUserRole> userRoleWrapper = new LambdaQueryWrapper<>();
        userRoleWrapper.eq(SysUserRole::getUserId, SecurityUtils.getUserId());
        List<SysUserRole> sysUserRoles = sysUserRoleService.list(userRoleWrapper);
        List<SysRole> sysRoles = null;
        if (CollUtil.isNotEmpty(sysUserRoles)) {
            Set<Long> roleIds = sysUserRoles.stream().map(SysUserRole::getRoleId).collect(Collectors.toSet());
            sysRoles = sysRoleService.listByIds(roleIds);
        }
        return sysRoles;
    }

    /**
     *  判断传入的年度ip是否考试过
     * @param yearId 年度id
     * @return 考试过返回true,未考试过返回false
     */
    private boolean hasTakenExam(Long yearId) {
        LambdaQueryWrapper<TestPaper> queryWrapper = new LambdaQueryWrapper<TestPaper>()
                .eq(TestPaper::getUserId, SecurityUtils.getUserId())
                .eq(TestPaper::getYearTypeId, yearId);
        TestPaper one = this.getOne(queryWrapper);
        if (one!= null) {
            return false;
        }
        return true;
    }



    /**
     * 根据配置信息,生成试卷,并且返回试卷信息
     * @return 试卷信息
     */
    private TestPaperVo generateTestPaper(Long yearId) {
         //1.获取从题库中获取单选题,并且写入答题卡的,并且转换答题卡的id
         List<AnswerSheet> singleChoice = saveSingleChoiceReturn(1L);//写入答题卡的,返回答题卡bean
        List<Long> singleChoiceIds =  AnswerSheetToList(singleChoice);

        //2.获取从题库中获取多选题,并且写入答题卡的,并且转换答题卡的id
        List<AnswerSheet> multipleChoice = saveSingleChoiceReturn(2L);//写入答题卡的,返回答题卡bean
        List<Long> multipleChoiceIds = AnswerSheetToList(multipleChoice);

        //3.获取从题库中获取判断题,并且写入答题卡的,并且转换答题卡的id
        List<AnswerSheet> ifQuestion = saveSingleChoiceReturn(3L);//写入答题卡的,返回答题卡bean
        List<Long> ifQuestionIds = AnswerSheetToList(ifQuestion);

        //4.把考试每个题 型出题数量 转为josn格式 [{"1":15},{"2":10},{"3":5}] , 1:单选题出15道,2:多选题出10道,3:判断题出5道
        String typeNumsJson = getMapToJsonString(examNacosConfig.getTypeNums());
        //5.每个题型占总分的百分百比例 转为josn格式 [{"1":20},{"2":30},{"3":50}] , 1:单选题占20%,2:多选题占30%,3:判断题占50%
        String mapToJsonString = getMapToJsonString(examNacosConfig.getConfig());
        //6.生成现在考试开始时间,考试结束时间时间等于+考试时长
        Date startTime = new Date();
        Date endTime = longToEndTime(examNacosConfig.getDuration());
        // 7.把答题卡的id转为josn格式:{ "singleChoice":[1, 2, 3], "multipleChoice":[22, 33], "ifQuestions":[333, 444]}
        String answerSheetIdsJson = getAnswerSheetIdsJson(singleChoiceIds, multipleChoiceIds, ifQuestionIds);
        //8.生成试卷
        User user = userService.getById(SecurityUtils.getUserId());
        TestPaper testPaper = new TestPaper()
                .setYearTypeId(yearId)//年度类型id
                .setUserId(SecurityUtils.getUserId())//用户id
                .setNickName(user.getNickName())//考生名字
                .setUserName(user.getUserName())//学号或者工号
                .setAnswerSheetIds(answerSheetIdsJson)//答题卡id
                .setTypeNums(typeNumsJson)//题型出题数量
                .setSettingTotalPoints(examNacosConfig.getTotalPoints())//总分
                .setPassTotal(examNacosConfig.getPassTotal())//合格线
                .setConfig(mapToJsonString)//每个题型占总分的百分百比例
                .setBeginTime(startTime)//考试开始时间
                .setEndTime(endTime);//考试结束时间
        boolean save = this.save(testPaper);
        if (!save) {
            throw new ServiceException("生成试卷失败");
        }
        //9.返回试卷信息,根据单选题的
        return testPaperResult(testPaper, singleChoice, multipleChoice, ifQuestion);
    }

    /**
     * 根据试卷信息,返回试卷信息
     * @param testPaper 试卷信息
     * @param singleChoice 单选题
     * @param multipleChoice 多选题
     * @param ifQuestion 判断题
     * @return 试卷信息
     */
    private TestPaperVo testPaperResult(TestPaper testPaper, List<AnswerSheet> singleChoice, List<AnswerSheet> multipleChoice, List<AnswerSheet> ifQuestion) {
        TestPaperVo dto = new TestPaperVo();
        //这里只是写入题目,没有写入题目
        List<Topic> singleChoiceList = BeanCopyUtils.copyBeans(singleChoice, Topic.class);
        List<Topic> multipleChoiceList = BeanCopyUtils.copyBeans(multipleChoice, Topic.class);
        List<Topic> ifQuestionList = BeanCopyUtils.copyBeans(ifQuestion, Topic.class);
        //写入选项
        optionSetList(singleChoiceList,singleChoice);
        optionSetList(multipleChoiceList,multipleChoice);
        optionSetList(ifQuestionList,ifQuestion);
        dto.setDuration(examNacosConfig.getDuration())
              .setTestPaperId(testPaper.getTestPaperId())
              .setSettingTotalPoints(testPaper.getSettingTotalPoints())
                .setSingleChoice(singleChoiceList)
                .setMultipleChoice(multipleChoiceList)
                .setIfQuestions(ifQuestionList);
        return dto;
    }

    /**
     * 把答题卡的题目选项转List的字符串,写入到题目集合的选项中 <br>
     * 答题卡选项json格式:[{"A":"选项A"},{"B":"选项B"},{"C":"选项C"},{"D":"选项D"}]
     * @param topicList 题目集合
     * @param answerSheetList 答题卡集合
     */
    private void optionSetList(List<Topic> topicList, List<AnswerSheet> answerSheetList) {
        answerSheetList.stream().forEach(answerSheet -> {
                topicList.stream().forEach(topic -> {
                    if(topic.getTextContext().equals(answerSheet.getTextContext())){
                        List<String> optionsList = JSONUtil.toList(answerSheet.getArrOptions(), String.class);
                        topic.setArrOptions(optionsList);
                        return;
                    }
                });
            });
    }

    /**
     *  转换答题卡集合的id
     * @param list 答题卡集合
     * @return 转换后的id集合
     */
    private List<Long> AnswerSheetToList(List<AnswerSheet> list) {
        return list.stream()
                .map(AnswerSheet::getAnswerSheetId)
                .collect(Collectors.toList());
    }

    /**
     * 获取答题卡的id转为josn格式:{ "singleChoice":[1, 2, 3], "multipleChoice":[22, 33], "ifQuestions":[333, 444]}
     * @param singleChoiceIds 单选题id集合
     * @param multipleChoiceIds 多选题id集合
     * @param ifQuestionIds 判断题id集合
     * @return 答题卡的id转为josn格式
     */
    private String getAnswerSheetIdsJson(List<Long> singleChoiceIds, List<Long> multipleChoiceIds, List<Long> ifQuestionIds) {
        // 创建 JSON 对象
        JSONObject jsonObject = new JSONObject();
        // 将各个集合放入对应的 JSON 字段中
        jsonObject.put("singleChoice", singleChoiceIds);
        jsonObject.put("multipleChoice", multipleChoiceIds);
        jsonObject.put("ifQuestions", ifQuestionIds);
        // 返回 JSON 字符串
        return jsonObject.toString();
    }


    /**
     * 转换考试结束时间
     * @param duration 考试时长(90等于90分钟)
     * @return 考试结束时间
     */
    private Date longToEndTime(Long duration) {
        return new Date(System.currentTimeMillis() + duration * 60 * 1000);
    }

    /**
     * 把map集合转为josn字符串
      * @return json字符串
     */
    private String getMapToJsonString(Map<Long, Long>  map) {
        // 使用流操作将 Map 转为 JSONArray
        JSONArray jsonArray = new JSONArray(
                map.entrySet()
                        .stream()
                        .map(entry -> {
                            JSONObject jsonObject = new JSONObject();
                            jsonObject.put(String.valueOf(entry.getKey()), entry.getValue());
                            return jsonObject;
                        })
                        .collect(Collectors.toList())
        );
        return jsonArray.toString();
    }

    /**
     * 根据传入题目类型,获取题目数量,从题库中随机获取单选题,并且写入答题卡的,并且转换答题卡的id<br>
     * 题目类型:1:单选题,2:多选题,3:判断题
     * @param Type 题目类型
     * @return 答题卡的i
     */
    private List<AnswerSheet> saveSingleChoiceReturn(long Type) {
        Long aLong = examNacosConfig.getTypeNums().get(Type);//获取题目的数量
        //1.从题库中随机获对对应提醒的数量
        List<QuestionBank> list = questionBankService.getRandomQuestions(Type, aLong);
        //2.写入答题卡的
        List<AnswerSheet> beans = BeanCopyUtils.copyBeans(list, AnswerSheet.class);
        Long userId = SecurityUtils.getUserId();
        beans.forEach(e-> e.setUserId(userId).setQuestionType(Type));
        beans.forEach(this::resetCommonFields);//重置公共字段
        boolean b = answerSheetService.saveBatch(beans);
        if (!b) {
            throw new ServiceException("写入答题卡失败");
        }
        return beans;
    }


    /**
     * 重置公共字段
     */
    private void resetCommonFields(AnswerSheet AnswerSheet) {
        AnswerSheet.setCreateBy(null)
                .setUpdateBy(null)
                .setCreateBy(null);
    }

    /**
     *  判断传入的年度ip是否考试过
     * @param yearId 年度id
     * @return 考试过返回true,未考试过返回false
     */
    private boolean checkUserYearListIdExamTime(Long yearId) {
        LambdaQueryWrapper<TestPaper> queryWrapper = new LambdaQueryWrapper<TestPaper>()
                .eq(TestPaper::getUserId, SecurityUtils.getUserId())
                .eq(TestPaper::getYearTypeId, yearId);
        TestPaper one = this.getOne(queryWrapper);
        if (one!= null) {
            return false;
        }
        return true;
    }


    /**
     * 根据用户当前的年度id,当前时间在合法考试时间<br>
     * 不合法则抛出异常
     * @param userYearTypeId 用户当前的年度id集合
     * @return 合法的年度id
     */
    private Long checkUserYearListIdExamTime(List<Long> userYearTypeId) {
        //1.获取当前时间
        Long currentTime = System.currentTimeMillis();
        //2.根据用户的年度id
        List<YearType> typeList = yearTypeService.listByIds(userYearTypeId);
        if(typeList.isEmpty()){
            throw new ServiceException("当前用户没有资格进行考试",400);
        }
        //3.判断当前时间是否在考试时间内
        int count = 0;
        Long yearsId = null;
        for(YearType yearType:typeList){
            if(isExamTime(yearType,currentTime)){
                count++;
                yearsId = yearType.getYearTypeId();
            }
        }
        if(count == 0){
            throw new ServiceException("当前时间不在考试时间内",400);
        }
        return yearsId;
    }
    /**
     * 判断当前时间是否在考试时间内
     * @param yearType 年度类型
     * @param currentTime 当前时间
     * @return true:在考试时间内,false:不在考试时间内
     */
    private boolean isExamTime(YearType yearType,Long currentTime){
        // 当前时间转为 Date 类型
        Date currentDate = new Date(currentTime);

        // 获取年度表中的考试开始和结束时间
        Date beginTime = yearType.getBeginTime();
        Date endTime = yearType.getEndTime();

        // 判断当前时间是否在考试时间范围内
        if (currentDate.after(beginTime) && currentDate.before(endTime)) {
            return true;
        } else {
            return false;
        }
    }

    /**
     * 获取当前用户的考试资格的年度id
     * @return 当前用户的考试资格的年度资格集合
     */
    private List<ExamEligibility> getUserYearTypeId() {
        Long userId = SecurityUtils.getUserId();
        List<ExamEligibility> list = examEligibilityService.list(new LambdaQueryWrapper<ExamEligibility>().eq(ExamEligibility::getUserId, userId));
        if (list.isEmpty()) {
            throw new ServiceException("当前用户没有资格进行考试");
        }
        return list;
    }
}

