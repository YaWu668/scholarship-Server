package com.xk.pojo;

import lombok.Data;

/**
 * 申请表的备注信息
 */
@Data
public class RemarkDTO {
    /**
     * 老师备注
     */
    private String teacher;
    /**
     * 学院的备注信息
     */
    private String college;
    /**
     * 学校备注信息
     */
    private String admin;
}
