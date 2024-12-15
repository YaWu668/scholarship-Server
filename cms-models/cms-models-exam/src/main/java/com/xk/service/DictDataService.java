package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xk.entity.DictData;


/**
 * 字典数据表(DictData)表服务接口
 *
 * @author YaWu
 * @since 2024-12-15 00:01:21
 */
public interface DictDataService extends IService<DictData> {
    /**
     * 检查字典数据是否存在
     * @param dictValue 字典数据值
     * @param dictType 字典类型
     * @return true表示存在,false表示不存在
     */
     boolean checkDictData(Long dictValue, String dictType) ;
}

