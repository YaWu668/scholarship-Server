package com.xk.entity;

import java.util.Date;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 年度表(YearType)表实体类
 *
 * @author YaWu
 * @since 2024-12-14 23:52:47
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("t_year_type")
public class YearType  {
    //年度表的id
    @TableId
    private Long yearTypeId;

    //年度表的名字
    private String yearTypeName;
    //开始考试时间
    private Date beginTime;
    //结束考试时间
    private Date endTime;
    //备注
    private String remark;
    //创建时间
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;
    //创建人的用户id
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;
    //更新时间有数据修改会自动更新
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;
    //删除标志（0代表存在 1代表删除）
    @TableLogic(value = "0", delval = "1")
    private String delFlag;



}
