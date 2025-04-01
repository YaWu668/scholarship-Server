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
 * 评奖年度表(AnnuPrize)实体类
 *
 * @author yawu
 * @since 2025-03-18 16:34:34
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("q_annu_prize")
@lombok.experimental.Accessors(chain = true)
public class AnnuPrize extends BaseEntity implements Serializable {
    private static final long serialVersionUID = -1L;

   /**
    * 评奖年度id
    */
   @TableId(type = IdType.AUTO)
   private Long annuPrizeId;

   /**
    * 评奖年度名称
    */
    private String annuPrizeName;

   /**
    * 开始时间
    */
    private Date startTime;

   /**
    * 结束时间
    */
    private Date endTime;

   /**
    * 关联学生手册的年度id
    */
    private Long yearTypeId;

   /**
    * 需要年级[2022级,2021级,2020级] 因为评奖只有 会 大一到大四才会,只能有3个年级才可以进行,返回列表最新创建年级列表
    */
    private String gradeLevelRequired;
    /**
     * 存储需要年级的节点id,这个不需要传入,会根据需要传入的年级自动转为节点id 存储格式: [11,222,333]
     */
    private String nodeId;

   /**
    * 删除标志（0代表存在 1代表删除）
    */
   @TableLogic(value = "0", delval = "1")
   private String delFlag;
}

