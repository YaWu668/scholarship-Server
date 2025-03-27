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
 * 成绩表(Scores)实体类
 *
 * @author yawu
 * @since 2025-03-18 16:34:57
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@lombok.experimental.Accessors(chain = true)
@TableName("q_scores")
public class Scores extends BaseEntity implements Serializable {
    private static final long serialVersionUID = -1L;

   /**
    * 成绩表id
    */
   @TableId(type = IdType.AUTO)
   private Long scoresId;

   /**
    * 奖学金申请表的id
    */
    private Long annuPrizeApplyId;

   /**
    * 学期
    */
    private String semester;

   /**
    * 课程编号
    */
    private String lessonProgramNumber;

   /**
    * 课程名称
    */
    private String courseName;

   /**
    * 分数所有文字分数都默认为0,导入时候存在 不及格:45 及格:65 中:75 良:85 优:95 其他导入成绩全部为0分 并且给当前用户记录挂科
    */
    private String scores;

   /**
    * 学分
    */
    private String credits;

   /**
    * 成绩类别 只有<正考>参与计算 还存在重修
    */
    private String gradeCategory;

   /**
    * 是否计算学分积 N代表:不计算,Y代表:计算
    */
    private String isCreditCredits;

   /**
    * 删除标志（0代表存在 1代表删除）
    */
   @TableLogic(value = "0", delval = "1")
   private String delFlag;
}

