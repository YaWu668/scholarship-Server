package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xk.entity.Scores;
import com.xk.mapper.ScoresMapper;
import com.xk.service.ScoresService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 成绩表(Scores)表服务实现类
 *
 * @author yawu
 * @since 2025-03-15 13:37:47
 */
@RequiredArgsConstructor
@Service("scoresService")
public class ScoresServiceImpl extends ServiceImpl<ScoresMapper, Scores> implements ScoresService {

}

