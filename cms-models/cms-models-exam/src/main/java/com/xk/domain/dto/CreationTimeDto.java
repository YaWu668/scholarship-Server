package com.xk.domain.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import java.util.Date;

@lombok.Data
public class CreationTimeDto {
    /**
     * 考试开始时间:格式yyyy-MM-dd HH:mm:ss
     */
    @NotNull(message = "考试开始时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date beginTime;
    /**
     * 考试结束时间:格式yyyy-MM-dd
     */
    @NotNull(message = "考试结束时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;
    /**
     * 年度名称
     */
    @NotNull(message = "年度名称不能为空")
    @Length(min = 1, max = 50, message = "年度名称长度必须在1-50之间")
    private String yearTypeName;
    //备注
    private String remark;
}
