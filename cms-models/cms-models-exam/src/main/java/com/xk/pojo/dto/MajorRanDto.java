package com.xk.pojo.dto;

import com.xk.domain.query.PageQuery;
import lombok.Data;

/**
 * 获取奖学金列表
 */
@Data
public class MajorRanDto extends PageQuery {
    /**
     * 节点id
     */
    private  Long nodeId;
    /**
     * 评奖年度id
     */
    private Long yearlyId;
    /**
     * 英语4级合格, true查询合格,false查询不合格
     */
    private Boolean englishQualified;

    /**
     * 英语平均分合格,true查询合格,false查询不合格
     */
    private Boolean englishAverageQualified;

    /**
     * 德育分合格,true查询合格,false查询不合格
     */
    private Boolean moralQualified;

    /**
     * 是否挂科 true查询挂科,false查询未挂科
     */
    private Boolean fail;

    /**
     * 是否违纪 true查询违纪,false查询未违纪
     */
    private Boolean isDisciplinary;
    /**
     * 查询学生手册是否合格,true查询合格,false查询不合格
     */
    private Boolean totalPoints;
    /**
     * 体测成绩合格,true查询合格,false查询不合格
     */
    private Boolean physicalMeasurements;
    /**
     * 状态搜索
     */
    private String status;
    /**
     * 搜索是否申请修改成绩 0:申请不通过 1:没有申请 2:申请通过
     */
    private String  isUpdateGrade;

}
