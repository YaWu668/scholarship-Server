package com.xk.domain.dto;

import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotNull;

@lombok.Data
public class CreateClassDto {
    /**
     * 班级名称,限制长度
     */
    @NotNull(message = "班级名称不能为空")
    @Length(min = 6,max = 40, message = "班级名称长度不能超过20,最小不能少于6个字符")
    private String collegeName;
    /**
     * 学院的字典
     */
    @NotNull(message = "请选择学院")
    private Long collegeVlaue;
}
