package com.xk.pojo.vo;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.xk.entity.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * 评奖年度Vo类
 *
 * @author yawu
 * @since 2025-03-18 16:34:34
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@lombok.experimental.Accessors(chain = true)
public class AnnuPrizeVo extends BaseEntity implements Serializable {

   /**
    * 评奖年度id
    */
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
    * 关联学生手册的年度名称
    */
    private String yearTypeName;

   /**
    * 需要年级[2022级,2021级,2020级] 因为评奖只有 会 大一到大四才会,只能有3个年级才可以进行,返回列表最新创建年级列表
    */
    private String gradeLevelRequired;

}

