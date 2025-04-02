package com.xk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xk.entity.AnnuHeadCount;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Map;


/**
 * 年度人数表(AnnuHeadCount)表数据库访问层
 *
 * @author yawu
 * @since 2025-03-15 13:32:35
 */
public interface AnnuHeadCountMapper extends BaseMapper<AnnuHeadCount> {
    /**
     * 根据学院班级id和获奖id查询获奖人数
     * @param collegeClassId 节点<学院节点 或者是 专业节点
     * @param annuPrizeId
     * @return
     */
    @Select({
            "SELECT",
            "grand_prize, first_prize, second_prize, third_prize",
            "FROM q_annu_head_count",
            "WHERE count_type = 'M'",
            "AND college_class_id = #{collegeClassId}",
            "AND annu_prize_id = #{annuPrizeId}",
            "AND del_flag = '0'"
    })
    Map<String, String> selectPrizeCounts(@Param("collegeClassId") Long collegeClassId,
                                          @Param("annuPrizeId") Long annuPrizeId);
}

