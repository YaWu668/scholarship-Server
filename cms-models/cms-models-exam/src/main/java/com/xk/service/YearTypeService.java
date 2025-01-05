package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cms.common.core.web.domain.Response;
import com.xk.domain.dto.CreationTimeDto;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.dto.QueryYearDto;
import com.xk.domain.dto.UpdateYearDto;
import com.xk.domain.vo.YearTypeVo;
import com.xk.entity.YearType;


/**
 * 年度表(YearType)表服务接口
 *
 * @author YaWu
 * @since 2024-12-14 23:52:49
 */
public interface YearTypeService extends IService<YearType> {
    /**
     * 创建年度
     */
    Response createYear(CreationTimeDto creationTimeDto);
    /**
     * 返回年度列表
     */
    PageDTO<YearTypeVo> queryYear(QueryYearDto queryYearDto);
    /**
     * 根据id年度修改
     */
    Response updateYear(UpdateYearDto updateYearDto);


}

