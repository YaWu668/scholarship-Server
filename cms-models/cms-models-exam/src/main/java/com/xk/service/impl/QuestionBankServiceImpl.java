package com.xk.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONUtil;
import com.alibaba.excel.exception.ExcelDataConvertException;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cms.common.core.exception.ServiceException;
import com.cms.common.core.utils.ExcelUtils;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.dto.QuestionBankDto;
import com.xk.domain.dto.QuestionBankExcelDto;
import com.xk.domain.vo.PracticeVO;
import com.xk.domain.vo.QuestionBankVo;
import com.xk.entity.QuestionBank;
import com.xk.enums.QuestionTypeEnum;
import com.xk.enums.SysRoleEnum;
import com.xk.mapper.QuestionBankMapper;
import com.xk.service.QuestionBankService;
import com.xk.service.SysRoleService;
import com.xk.service.SysUserRoleService;
import com.xk.utils.BeanCopyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 题库表(QuestionBank)表服务实现类
 *
 * @author YaWu
 * @since 2024-12-14 23:58:07
 */
@Service("questionBankService")
@RequiredArgsConstructor
public class QuestionBankServiceImpl extends ServiceImpl<QuestionBankMapper, QuestionBank> implements QuestionBankService {
    /**
     * 角色服务
     */
    private final SysRoleService sysRoleService;

    /**
     * 用户角色对照服务
     */
    private final SysUserRoleService sysUserRoleService;
    /**
     * 题库mapper
     */
    private final QuestionBankMapper questionBankMapper;

    @Override
    public List<QuestionBank> getRandomQuestions(Long questionType, Long limit) {
        if(questionType == null){
            throw  new ServiceException("questionType不能为空",500);
        }
        LambdaQueryWrapper<QuestionBank> queryWrapper= new LambdaQueryWrapper<QuestionBank>()
                .eq(QuestionBank::getQuestionType, questionType)
                .last("ORDER BY RAND() LIMIT " + limit); // 随机排序并限制数量
        List<QuestionBank> list = this.list(queryWrapper);
        if(list == null || list.size() == 0){// 当前题库类型没有题目
            throw  new ServiceException("当前题库类型:"+questionType+"没有题目",500);
        }
        if(list.size() != limit){// 剩余题目不足limit
            throw  new ServiceException("当前题库类型:"+questionType+"题库数量不足"+limit,500);
        }
        return list;
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public String importQuestionBank(MultipartFile file) {
        if (!sysRoleService.hasRole(SysRoleEnum.ADMIN, SysRoleEnum.QU_ADMIN)) {
            throw new ServiceException("只有管理员拥有导入题库的权限", 400);
        }
        List<QuestionBankExcelDto> questions;
        try {
            questions = ExcelUtils.read(file, QuestionBankExcelDto.class);
        } catch (ExcelDataConvertException e) {
            String errorMsg = String.format("第%d行第%d列发现非法题型：'%s'，支持类型：单选题/多选题/判断题",
                    e.getRowIndex() + 1,
                    e.getColumnIndex() + 1,
                    e.getCellData().getStringValue());
            throw new ServiceException(errorMsg, 400);
        }catch (IOException e) {
            throw new ServiceException("解析excel出错", 400);
        }
        if (CollUtil.isEmpty(questions)) {
            throw new ServiceException("导入数据为空", 400);
        }
        // 校验题目是否有重复
        checkFileDataDuplicate(questions);
        // 校验空数据
        checkBlankData(questions);
        // 校验题库导入内容是否正确
        checkQuestionCorrect(questions);
        // 保存新数据，如果有重复题目则不保存
        return saveNewQuestionBank(questions);
    }

    @Override
    public boolean getImportQuestionBankTemplate(HttpServletResponse response) {
        //构造示例数据
        List<QuestionBankExcelDto> data = new ArrayList<>();

        data.addAll(Arrays.asList(
                new QuestionBankExcelDto(1L,
                        "学生入学时，因故不能按期入学，应在几周内向学校请假？",
                        "1周", "2周", "3周", "4周", "B"),

                new QuestionBankExcelDto(2L,
                        "高等教育的任务包括哪些？",
                        "培养高级专门人才", "发展科学技术文化", "增加财政收入", "促进社会主义现代化", "ABD"),

                new QuestionBankExcelDto(3L,
                        "学生因违反校规校纪受到处分，处分档案会在学生毕业时自动销毁",
                        null, null, null, null, "错")
        ));

        try {

            ExcelUtils.write(response, "题库批量导入模板", "模板及示例数据",
                    QuestionBankExcelDto.class, data);

            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * 保存新数据，如果有重复题目则不保存
     * @param questions 题目列表
     * @return 返回导入结果
     */
    private String saveNewQuestionBank(List<QuestionBankExcelDto> questions) {
        List<QuestionBank> existQuestions = this.lambdaQuery()
                .in(QuestionBank::getTextContext, questions.stream().map(QuestionBankExcelDto::getTextContext).toArray())
                .list();
        List<QuestionBank> questionBanks = new ArrayList<>();
        List<String> messages = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            QuestionBankExcelDto question = questions.get(i);
            if (existQuestions.stream().anyMatch(q -> StrUtil.equals(q.getTextContext(), question.getTextContext()))) {
                // 已存在的数据不保存，返回提示信息
                messages.add("第" + (i + 2) + "行");
            } else {
                // 不存在的数据解析构建题库对象
                questionBanks.add(createQuestionBank(question));
            }
        }
        if (CollUtil.isNotEmpty(questionBanks)) {
            this.saveBatch(questionBanks);
        }
        return CollUtil.isEmpty(messages) ? "" : "已忽略重复的题目,重复行：" + CollUtil.join(messages, ",");
    }

    /**
     * 校验空数据
     * @param questions
     */
    private void checkBlankData(List<QuestionBankExcelDto> questions) {
        List<String> messages = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            QuestionBankExcelDto question = questions.get(i);
            List<String> rowMessages = new ArrayList<>();
            if (StrUtil.isBlank(question.getTextContext())) {
                rowMessages.add("题目内容");
            }
            if (question.getQuestionType() != null) {
                if (QuestionTypeEnum.SINGLE.getValue() == question.getQuestionType()
                        || QuestionTypeEnum.MULTIPLE.getValue() == question.getQuestionType()) {
                    if (StrUtil.isBlank(question.getOptionA())) {
                        rowMessages.add("选项A");
                    }
                    if (StrUtil.isBlank(question.getOptionB())) {
                        rowMessages.add("选项B");
                    }
                    if (StrUtil.isBlank(question.getOptionC())) {
                        rowMessages.add("选项C");
                    }
                    if (StrUtil.isBlank(question.getOptionD())) {
                        rowMessages.add("选项D");
                    }
                }
            }else {
                rowMessages.add("题目类型");
            }
            if (StrUtil.isBlank(question.getCorrect())) {
                rowMessages.add("答案");
            }
            if (CollUtil.isNotEmpty(rowMessages)) {
                messages.add("第" + (i + 2) + "行：" + CollUtil.join(rowMessages, ","));
            }
        }
        if (CollUtil.isNotEmpty(messages)) {
            throw new ServiceException("数据不允许为空：" + CollUtil.join(messages, "；"), 400);
        }
    }

    /**
     * 校验题目是否有重复
     * @param questions
     */
    private void checkFileDataDuplicate(List<QuestionBankExcelDto> questions) {
        List<String> messages = new ArrayList<>();
        Set<String> textContexts = new HashSet<>();
        for (int i = 0; i < questions.size(); i++) {
            QuestionBankExcelDto question = questions.get(i);
            if (textContexts.contains(question.getTextContext())) {
                messages.add("第" + (i + 2) + "行");
            }
            textContexts.add(question.getTextContext());
        }
        if (CollUtil.isNotEmpty(messages)) {
            throw new ServiceException("有题目重复,重复行：" + CollUtil.join(messages, ","), 400);
        }
    }

    /**
     * 构建题库对象
     * @param question
     * @return
     */
    private QuestionBank createQuestionBank(QuestionBankExcelDto question) {
        //构建选项
        JSONArray optionArr = JSONUtil.createArray();
        optionArr.add("A. " + question.getOptionA());
        optionArr.add("B. " + question.getOptionB());
        optionArr.add("C. " + question.getOptionC());
        optionArr.add("D. " + question.getOptionD());
        //构建正确答案
        JSONArray correctArr = JSONUtil.createArray();
        if (QuestionTypeEnum.SINGLE.getValue() == question.getQuestionType()
                || QuestionTypeEnum.MULTIPLE.getValue() == question.getQuestionType()) {
            for (String correct : question.getCorrect().split("")) {
                correctArr.add(replaceCorrectToNum(correct));
            }
        }
        if (QuestionTypeEnum.IF_QUESTION.getValue() == question.getQuestionType()) {
            correctArr.add(StrUtil.equals(question.getCorrect(), "对") ? 0 : 1);
        }
        QuestionBank questionBank = new QuestionBank();
        questionBank.setQuestionType(question.getQuestionType());
        questionBank.setCorrect(correctArr.toString());
        questionBank.setTextContext(question.getTextContext());
        if (QuestionTypeEnum.SINGLE.getValue() == question.getQuestionType()
                || QuestionTypeEnum.MULTIPLE.getValue() == question.getQuestionType()) {
            questionBank.setArrOptions(optionArr.toString());
        }
        return questionBank;
    }

    /**
     * 将英文选项转换成数字下标
     * @param correct
     * @return
     */
    private int replaceCorrectToNum(String correct) {
        if (StrUtil.equals(correct, "A")) {
            return 0;
        } else if (StrUtil.equals(correct, "B")) {
            return 1;
        } else if (StrUtil.equals(correct, "C")) {
            return 2;
        } else if (StrUtil.equals(correct, "D")) {
            return 3;
        } else {
            throw new ServiceException("单选题和多选题的答案只能为ABCD", 400);
        }
    }

    /**
     * 校验题库导入内容是否正确
     * @param questions
     */
    private void checkQuestionCorrect(List<QuestionBankExcelDto> questions) {
        List<String> typeMessages = new ArrayList<>();
        List<String> singleMessages = new ArrayList<>();
        List<String> multipleMessages = new ArrayList<>();
        List<String> ifQuestionMessages = new ArrayList<>();
        List<String> optionNullMessages = new ArrayList<>();
        List<String> contextNullMessages = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            QuestionBankExcelDto question = questions.get(i);
            if (!QuestionTypeEnum.hasType(question.getQuestionType())) {
                typeMessages.add("第" + (i + 2) + "行");
            }
            if (QuestionTypeEnum.SINGLE.getValue() == question.getQuestionType()
                    && StrUtil.length(question.getCorrect()) != 1) {
                singleMessages.add("第" + (i + 2) + "行");
            }
            if (QuestionTypeEnum.MULTIPLE.getValue() == question.getQuestionType()
                    && StrUtil.length(question.getCorrect()) <= 1) {
                multipleMessages.add("第" + (i + 2) + "行");
            }
            if (QuestionTypeEnum.IF_QUESTION.getValue() == question.getQuestionType()
                    && !StrUtil.equalsAny(question.getCorrect(), "对", "错")) {
                ifQuestionMessages.add("第" + (i + 2) + "行");
            }
            if ((QuestionTypeEnum.SINGLE.getValue() == question.getQuestionType()
                    || QuestionTypeEnum.MULTIPLE.getValue() == question.getQuestionType())
                    && (StrUtil.isBlank(question.getOptionA()) || StrUtil.isBlank(question.getOptionB())
                    || StrUtil.isBlank(question.getOptionC())  || StrUtil.isBlank(question.getOptionD()))) {
                optionNullMessages.add("第" + (i + 2) + "行");
            }
            if (StrUtil.isBlank(question.getTextContext())) {
                contextNullMessages.add("第" + (i + 2) + "行");
            }
        }
        List<String> messages = new ArrayList<>();
        if (CollUtil.isNotEmpty(typeMessages)) {
            messages.add("存在错误的问题类型，类型只支持：1:单选题,2:多选题,3:判断题,错误行：" + CollUtil.join(typeMessages, ","));
        }
        if (CollUtil.isNotEmpty(singleMessages)) {
            messages.add("单选题的答案必须为1个选项,错误行：" + CollUtil.join(singleMessages, ","));
        }
        if (CollUtil.isNotEmpty(multipleMessages)) {
            messages.add("多选题的答案至少为2个选项,错误行：" + CollUtil.join(multipleMessages, ","));
        }
        if (CollUtil.isNotEmpty(ifQuestionMessages)) {
            messages.add("判断题的答案只能为\"对\"或\"错\",错误行：" + CollUtil.join(ifQuestionMessages, ","));
        }
        if (CollUtil.isNotEmpty(optionNullMessages)) {
            messages.add("单选题和多选题的4个选项都不允许为空,错误行：" + CollUtil.join(optionNullMessages, ","));
        }
        if (CollUtil.isNotEmpty(contextNullMessages)) {
            messages.add("题目不允许为空,错误行：" + CollUtil.join(contextNullMessages, ","));
        }
        if (CollUtil.isNotEmpty(messages)) {
            throw new ServiceException(CollUtil.join(messages, "；"), 400);
        }
    }

    @Override
    public PracticeVO getPractice() {
        //1.随机获取一条记录
        QuestionBank randomQuestion = questionBankMapper.getRandomQuestion();
        //2.封装
        PracticeVO practiceVO = BeanCopyUtils.copyBean(randomQuestion, PracticeVO.class);
        //3.正确答案
        JSONArray correct = JSONUtil.parseArray(randomQuestion.getCorrect());
        List<String> correctArr = JSONUtil.toList(correct, String.class);
        //4.选项
        JSONArray arrOptions = JSONUtil.parseArray(randomQuestion.getArrOptions());
        List<String> arrOptionsArr = JSONUtil.toList(arrOptions, String.class);
        practiceVO.setCorrectArr(correctArr);
        practiceVO.setArrOptionsArr(arrOptionsArr);
        return practiceVO;
    }

    @Override
    public PageDTO<QuestionBankVo> getQuestionBankList(QuestionBankDto questionBankDto) {
        //1.构造条件
        Page<QuestionBank> page = questionBankDto.toMpPageDefaultSortByCreateTimeDesc();
        LambdaQueryWrapper<QuestionBank> queryWrapper = new LambdaQueryWrapper<QuestionBank>()
                .eq(questionBankDto.getQuestionType() != null, QuestionBank::getQuestionType, questionBankDto.getQuestionType())
                .like(StrUtil.isNotBlank(questionBankDto.getTextContext()), QuestionBank::getTextContext, questionBankDto.getTextContext());
        this.page(page, queryWrapper);
        return PageDTO.of(page,e->{
            QuestionBankVo vo = BeanCopyUtils.copyBean(e, QuestionBankVo.class);
            //选项
            JSONArray arrOptions = JSONUtil.parseArray(e.getArrOptions());
            List<String> arrOptionsArr = JSONUtil.toList(arrOptions, String.class);
            //正确答案
            JSONArray correct = JSONUtil.parseArray(e.getCorrect());
            List<String> correctArr = JSONUtil.toList(correct, String.class);
            //转为vo
            vo.setArrOptions(arrOptionsArr);
            vo.setCorrect(correctArr);
            return vo;
        });
    }
}

