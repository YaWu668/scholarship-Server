package com.xk.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONUtil;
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
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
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
    public void importQuestionBank(MultipartFile file) {
        if (!sysRoleService.hasRole(SysRoleEnum.ADMIN, SysRoleEnum.QU_ADMIN)) {
            throw new ServiceException("只有管理员拥有导入题库的权限", 400);
        }
        List<QuestionBankExcelDto> questions;
        try {
            questions = ExcelUtils.read(file, QuestionBankExcelDto.class);
        } catch (IOException e) {
            throw new ServiceException("解析excel出错", 400);
        }
        if (CollUtil.isEmpty(questions)) {
            throw new ServiceException("导入数据为空", 400);
        }
        List<QuestionBank> questionBanks = new ArrayList<>();
        for (QuestionBankExcelDto question : questions) {
            //校验题库导入内容是否正确
            checkQuestion(question);
            //解析构建题库对象
            questionBanks.add(createQuestionBank(question));
        }
        // 校验题库是否重复
        List<String> list = questionBanks.stream()
                .map(e -> e.getTextContext())
                .collect(Collectors.toList());

        List<QuestionBank> repeatTheQuestion = this.lambdaQuery()
                .in(QuestionBank::getTextContext, list)
                .list();
        //有重复,抛出错误信息
        if (repeatTheQuestion.size() > 0){
            StringBuffer sb = new StringBuffer();
            repeatTheQuestion.forEach(e->{
                // 题目: + xx
                sb.append("题目:").append(e.getTextContext()).append(" \n");
            });
            throw new ServiceException("该年度下已存在该题目\n"+sb, 400);
        }

        boolean b = this.saveBatch(questionBanks);
        if (!b) {
            throw new ServiceException("导入失败",400);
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
     * @param question
     */
    private void checkQuestion(QuestionBankExcelDto question) {
        if (!QuestionTypeEnum.hasType(question.getQuestionType())) {
            throw new ServiceException("存在错误的问题类型，类型只支持：1:单选题,2:多选题,3:判断题", 400);
        }
        if (QuestionTypeEnum.SINGLE.getValue() == question.getQuestionType()
                && StrUtil.length(question.getCorrect()) != 1) {
            throw new ServiceException("单选题的答案必须为1个选项", 400);
        }
        if (QuestionTypeEnum.MULTIPLE.getValue() == question.getQuestionType()
                && StrUtil.length(question.getCorrect()) <= 1) {
            throw new ServiceException("多选题的答案至少为2个选项", 400);
        }
        if (QuestionTypeEnum.IF_QUESTION.getValue() == question.getQuestionType()
                && !StrUtil.equalsAny(question.getCorrect(), "对", "错")) {
            throw new ServiceException("判断题的答案只能为\"对\"或\"错\"", 400);
        }
        if ((QuestionTypeEnum.SINGLE.getValue() == question.getQuestionType()
                || QuestionTypeEnum.MULTIPLE.getValue() == question.getQuestionType())
                && (StrUtil.isBlank(question.getOptionA()) || StrUtil.isBlank(question.getOptionB())
                || StrUtil.isBlank(question.getOptionC())  || StrUtil.isBlank(question.getOptionD()))) {
            throw new ServiceException("单选题和多选题的4个选项都不允许为空", 400);
        }
        if (StrUtil.isBlank(question.getTextContext())) {
            throw new ServiceException("题目不允许为空", 400);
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

