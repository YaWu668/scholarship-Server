package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xk.entity.AnnuPrize;
import com.xk.pojo.vo.dto.CreateAnnuPrize;

import javax.validation.Valid;


/**
 * 评奖年度表(AnnuPrize)表服务接口
 *
 * @author yawu
 * @since 2025-03-15 13:34:39
 */
public interface AnnuPrizeService extends IService<AnnuPrize> {
    /**
     * 0.创建评奖年,正常参数校验<br>
     * 1.创建年度人数表<br>
     * 2.创建年度人数表,根据选择年级进行创建,从专业进行一级到学院<br>
     * 3.创建申请表
     * @param request
     * @return
     */
    boolean createAnnuPrize(@Valid CreateAnnuPrize request);
}

