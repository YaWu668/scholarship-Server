package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xk.domain.dto.PageDTO;
import com.xk.entity.AnnuPrize;
import com.xk.pojo.dto.AnnuPrizeDto;
import com.xk.pojo.dto.AnnuPrizeQueryDTO;
import com.xk.pojo.dto.CreateAnnuPrize;
import com.xk.pojo.dto.UpdateAnnuPrize;
import com.xk.pojo.vo.AnnuPrizeVo;

import javax.validation.Valid;
import java.util.List;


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

    /**
     * 获取评奖年度列表(分页)
     * @param dto
     * @return
     */
    PageDTO<AnnuPrizeVo> getAnnuPrizeList(AnnuPrizeDto dto);

    /**
     * 修改评奖年度
     * @param request
     * @return
     */
    boolean updateAnnuPrize( UpdateAnnuPrize request);

    /**
     * 根据id删除评奖年度
     * @param annuPrizeId
     * @return
     */
    boolean deleteAnnuPrize(Long annuPrizeId);

}

