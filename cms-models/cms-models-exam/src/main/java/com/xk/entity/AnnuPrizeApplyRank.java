package com.xk.entity;


import java.io.Serializable;
import java.util.List;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.xk.pojo.vo.ScoresVo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * (AnnuPrizeApplyRank)实体类
 *
 * @author yawu
 * @since 2025-03-26 14:51:51
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("v_annu_prize_apply_rank")
@lombok.experimental.Accessors(chain = true)
public class AnnuPrizeApplyRank extends BaseEntity implements Serializable {
    private static final long serialVersionUID = -1L;
    /**
     * 账号
     */
    @TableField(exist = false)
    private String userName;
    /**
     * 姓名
     */
    @TableField(exist = false)
    private String nickName;
   /**
    * 奖学金申请表id
    */
   @TableId(type = IdType.AUTO)
   private Long annuPrizeApplyId;

   /**
    * 评奖年度id
    */
    private Long annuPrizeId;

   /**
    * 学生表的id
    */
    private Long studnetUserId;

   /**
    * 班级的id
    */
    private Long collegeClassId;

   /**
    * 专业的id
    */
    private Long majorId;

   /**
    * 4级分数(从用户表当中cv),修改时候同时修改用户表的4级成绩
    */
    private String englishLevelFour;

   /**
    * 是否申请修改成绩(在奖学金的未申请和已申请状态进行修改) 0:申请失败(可以重复申请) 1:表示: 没有申请  2:有申请   3:申请成功
    */
    private String isUpdateGrade;

   /**
    * 修改备注(老师对学生的申请修改的备注)
    */
    private String updateRemark;

   /**
    * 修改成绩材料说明
    */
    private String material;

   /**
    * 成绩修改材料证明 URL存储示例: ["URL1","URL2"]
    */
    private String levelUrl;

   /**
    * 项目状态(基础条件符合才可以申请否则不可以申请)  -2:学校  -1:学院拒绝    0:驳回(根据条件系统自动判断,不合格直接驳回,老师也可以手动添加为通过) 1:未申请 2:已申请(没有问题申请)  3:通过(也可以手动剔除为驳回) 4:学院审核 5:学校审核 6.申请成2功
    */
    private String status;

   /**
    * 德育分 nacos设置85
    */
    private String moralEducationPoints;

   /**
    * 是否挂科 N无挂科 Y有挂科 (无挂科/缓考(个人原因)/旷考/补考/取消),根据导入分数进行判断,有就直接写为Y,或者手动加入成绩
    */
    private String isFail;

   /**
    * 是否有违规 默认N,  N代没有违规  Y代表有违规
    */
    private String isDisciplinary;

   /**
    * 违纪情况,只要有违纪记录,存在不可以评奖
    */
    private String disciplinary;

   /**
    * 体测成绩 (只能导入一次) nacos设置60
    */
    private String physicalTestScores;

   /**
    * 学分积(成绩变化一次计算一次)
    */
    private String creditCredits;

   /**
    * 学手册分数(90为合格)
    */
    private String totalPoints;

   /**
    * 平均英语成绩 nacos设置70
    */
    private String averageEnglishScore;

   /**
    * 备注审核不通过内容,格式如下{  "teacher":"老师审核不通过的备注","college":"学院审核不通过备注","admin":"学校审核不同备注"}
    */
    private String remark;
    /**
     * 成绩排名,没有排名为null
     */
    private Long creditRank;
    /**
     * 获奖等级
     */
    @TableField(exist = false)
    private String awardLevel;

    /**
     * 数量完全动态
     */
    @TableField(exist = false)
    private List<ScoresVo> scoresList;
}

