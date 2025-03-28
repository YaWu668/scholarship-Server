package com.xk.pojo.dto;

import com.xk.domain.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class AnnuPrizeQueryDTO extends PageQuery {
    /**
     * 评奖年度名称（模糊查询）
     */
    private String annuPrizeName;

    /**
     * 开始时间范围查询-起始
     */
    private Date startTimeBegin;

    /**
     * 开始时间范围查询-结束
     */
    private Date startTimeEnd;

    /**
     * 结束时间范围查询-起始
     */
    private Date endTimeBegin;

    /**
     * 结束时间范围查询-结束
     */
    private Date endTimeEnd;

    /**
     * 关联学生手册的年度id
     */
    private Long yearTypeId;

    /**
     * 需要年级（精确匹配JSON数组）
     */
    private List<String> gradeLevelRequired;
}
