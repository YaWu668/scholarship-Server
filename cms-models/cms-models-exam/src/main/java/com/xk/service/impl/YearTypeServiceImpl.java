package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xk.entity.YearType;
import com.xk.mapper.YearTypeMapper;
import com.xk.service.YearTypeService;
import org.springframework.stereotype.Service;

/**
 * 年度表(YearType)表服务实现类
 *
 * @author YaWu
 * @since 2024-12-14 23:52:52
 */
@Service("yearTypeService")
public class YearTypeServiceImpl extends ServiceImpl<YearTypeMapper, YearType> implements YearTypeService {

}

