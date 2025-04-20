package com.xk.pojo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 申请表的申请修改成绩字段的信息封装
 */
@Data
public class MaterialDTO {

    /**
     * 排序序号
     */
    private Long sort;

    /**
     * 申请说明
     */
    private String explain;

    /**
     * 图片URL列表
     */
    private List<String> imgUrls;

    /**
     * 老师备注
     */
    private String teacherRemark;

    /**
     * 申请时间
     */
    private String applyTime;
}
