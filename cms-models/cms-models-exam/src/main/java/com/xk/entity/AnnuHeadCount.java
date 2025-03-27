package com.xk.entity;


import java.io.Serializable;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 年度人数表(AnnuHeadCount)实体类
 *
 * @author yawu
 * @since 2025-03-18 16:34:26
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("q_annu_head_count")
@lombok.experimental.Accessors(chain = true)
public class AnnuHeadCount extends BaseEntity implements Serializable {
    private static final long serialVersionUID = -1L;

   /**
    * 年度人数id
    */
   @TableId(type = IdType.AUTO)
   private Long annuHeadCountId;

   /**
    * 类型 C表示:学院  M表示:专业(同年级同专业)
    */
    private String countType;

   /**
    * 关联结构表的id(设置学院或者同专业同年级的id 就学院id 或者 专业id)
    */
    private Long collegeClassId;

   /**
    * 评奖年度表的id
    */
    private Long annuPrizeId;

   /**
    * 总人数(包含子节点)
    */
    private String total;

   /**
    * 获奖总人数(人工设定名额) ps:学院类型这个值无效  一开始年级的 人工名额 = 计算名额,因为年级会四合五入 , 年级人工和超出学院的总人数就不可以 评奖,
    */
    private String winningTotal;

   /**
    * 获奖总人数(系统自动计算,学院计算只会计算舍) 学院的子节点 所有人工设定名额和 超出这个值就无法进行人数评奖
    */
    private String countWinningTotal;

   /**
    * 总获奖人数使用数量(已使用名额)
    */
    private String useWinningTotal;

   /**
    * 特等奖人数(只计算名额数量)
    */
    private String grandPrize;

   /**
    * 一等奖人数(只计算名额数量)
    */
    private String firstPrize;

   /**
    * 二等奖人数(只计算名额数量)
    */
    private String secondPrize;

   /**
    * 三等奖人数(只计算名额数量)
    */
    private String thirdPrize;

   /**
    * 删除标志（0代表存在 1代表删除）
    */
    @TableLogic(value = "0", delval = "1")
   private String delFlag;
}

