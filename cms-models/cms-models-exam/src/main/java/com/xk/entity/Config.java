package com.xk.entity;

import java.util.Date;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
/**
 * 参数配置表(Config)表实体类
 *
 * @author yawu
 * @since 2025-02-26 19:01:49
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("sys_config")
public class Config  {
//参数主键
    @TableId
    private Integer configId;

//参数名称
    private String configName;
//参数键名
    private String configKey;
//参数键值
    private String configValue;
//系统内置（Y是 N否）
    private String configType;
    //创建时间
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;
    //创建人的用户名
    @TableField(fill = FieldFill.INSERT)
    private String createBy;
    //更新时间有数据修改会自动更新
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updateBy;
//备注
    private String remark;



}
