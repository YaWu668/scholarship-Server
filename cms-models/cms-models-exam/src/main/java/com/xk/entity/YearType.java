package com.xk.entity;

import java.util.Date;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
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
    private Date createTime;
    //创建人的用户id
    private Long createBy;
    //更新时间有数据修改会自动更新
    private Date updateTime;
    //删除标志（0代表存在 1代表删除）
//    @TableLogic(value = "0", delval = "1")
    private String delFlag;



}
