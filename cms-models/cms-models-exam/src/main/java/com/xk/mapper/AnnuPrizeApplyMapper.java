package com.xk.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.github.pagehelper.Page;
import com.xk.entity.AnnuPrizeApply;
import com.xk.pojo.dto.ApplyUpdateInfo;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;


/**
 * 奖学金申请表(AnnuPrizeApply)表数据库访问层
 *
 * @author yawu
 * @since 2025-03-15 13:35:48
 */
public interface AnnuPrizeApplyMapper extends BaseMapper<AnnuPrizeApply> {

}

