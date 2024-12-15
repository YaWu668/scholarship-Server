package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xk.entity.AnswerSheet;
import com.xk.mapper.AnswerSheetMapper;
import com.xk.service.AnswerSheetService;
import org.springframework.stereotype.Service;

/**
 * 答题卡表(AnswerSheet)表服务实现类
 *
 * @author YaWu
 * @since 2024-12-15 00:00:18
 */
@Service("answerSheetService")
public class AnswerSheetServiceImpl extends ServiceImpl<AnswerSheetMapper, AnswerSheet> implements AnswerSheetService {

}

