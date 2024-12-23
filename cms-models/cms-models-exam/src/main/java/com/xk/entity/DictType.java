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
 * 字典类型表(DictType)表实体类
 *
 * @author YaWu
 * @since 2024-12-15 00:02:19
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("sys_dict_type")
public class DictType  {
    //字典主键
    @TableId
    private Long dictId;

    //字典名称
    private String dictName;
    //字典类型
    private String dictType;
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
