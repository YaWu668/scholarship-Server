package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xk.entity.DictType;
import com.xk.mapper.DictTypeMapper;
import com.xk.service.DictTypeService;
import org.springframework.stereotype.Service;

/**
 * 字典类型表(DictType)表服务实现类
 *
 * @author YaWu
 * @since 2024-12-15 00:02:20
 */
@Service("dictTypeService")
public class DictTypeServiceImpl extends ServiceImpl<DictTypeMapper, DictType> implements DictTypeService {

}

