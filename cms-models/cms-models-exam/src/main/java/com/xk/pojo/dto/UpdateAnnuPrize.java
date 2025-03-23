package com.xk.pojo.dto;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.*;
import java.util.Date;
import java.util.List;

/**
 * 创建评奖年度参数
 */
@Data
@lombok.experimental.Accessors(chain = true)
public class UpdateAnnuPrize {
    /**
     * 评奖年度id
     */
    @NotNull(message = "评奖年度id不能为空")
    @Min(value = 1,message = "请输入合法评奖年度id")
    private Long annuPrizeId;
    /**
     * 评奖年度名称
     */
    @Length(min=3,max = 20, message = "评奖年度名称长度必须介于 3 和 20 之间")
    @NotBlank(message = "评奖年度名称不能为空")
    private String annuPrizeName;

    /**
     * 开始时间 (必须大于当前时间)
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @NotBlank(message = "开始时间不能为空")
    @Future(message = "开始时间必须大于当前时间")
    private Date startTime;

    /**
     * 结束时间(必须大于当前时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @NotBlank(message = "结束时间不能为空")
    @Future(message = "结束时间必须大于当前时间")
    private Date endTime;
    /**
     * 学生手册年度id
     */
    @NotNull(message = "请选择学生手册的年度选项进行绑定")
    @Min(value = 1,message = "请输入合法学生手册年度选项")
    private Long yearTypeId;
    /**
     * 选择年级进行评奖,传入的年级的名字,不是年级的id [2020级,2021级]
     */
    @NotNull(message = "请选选择年级进行评奖")
    @Size(min = 1,message = "请选最少一个年级进行评奖")
    private List<String> gradeLevelRequired;
}
