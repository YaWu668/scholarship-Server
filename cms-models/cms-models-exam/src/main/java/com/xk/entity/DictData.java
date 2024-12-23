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
 * 字典数据表(DictData)表实体类
 *
 * @author YaWu
 * @since 2024-12-15 00:01:21
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("sys_dict_data")
public class DictData  {
    //字典编码
    @TableId
    private Long dictCode;

    //字典排序
    private Integer dictSort;
    //字典标签
    private String dictLabel;
    //字典键值
    private String dictValue;
    //字典类型
    private String dictType;
    //样式属性（其他样式扩展）
    private String cssClass;
    //表格回显样式
    private String listClass;
    //是否默认（Y是 N否）
    private String isDefault;
    //状态（0正常 1停用）
    private String status;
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
    //备注
    private String remark;



}
