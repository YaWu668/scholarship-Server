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

    Response createYear(CreationTimeDto creationTimeDto);

    PageDTO<YearTypeVo> queryYear(QueryYearDto queryYearDto);

    Response updateYear(UpdateYearDto updateYearDto);
}

