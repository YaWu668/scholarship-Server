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
 * 不参与计算学分积课程(NotCreditCredits)实体类
 *
 * @author yawu
 * @since 2025-03-18 16:34:51
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("q_not_credit_credits")
@lombok.experimental.Accessors(chain = true)
public class NotCreditCredits extends BaseEntity implements Serializable {
    private static final long serialVersionUID = -1L;

   /**
    * 不参与计算学分积课程id
    */
   @TableId(type = IdType.AUTO)
   private Long notCreditCreditsId;

   /**
    * 课程编号
    */
    private String lessonProgramNumber;

   /**
    * 课程名称
    */
    private String courseName;

   /**
    * 删除标志（0代表存在 1代表删除）
    */
   @TableLogic(value = "0", delval = "1")
   private String delFlag;

}

