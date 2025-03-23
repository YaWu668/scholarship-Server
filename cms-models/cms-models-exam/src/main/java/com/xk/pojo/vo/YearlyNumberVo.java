package com.xk.pojo.vo;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 根据节点id和年度id获取,当前节点设置年度人数
 */
@Data
@Accessors(chain = true)
public class YearlyNumberVo {
    /**
     * 总人数包含子节点
     */
    private String total;
    /**
     * 获奖人数(人工设定名额  专业类型结果是:四舍五入)  ps:学院类型这个值无效,学院类型这个值就算有数据也不要展示
     */
    private String winningTotal;
    /**
     * 获奖总人数(系统自动计算,学院类型计算出来结果:只舍不入 , 专业类型结果是:四舍五入)
     */
    private String  countWinningTotal;
    /**
     * 总获奖人数使用数量(已使用名额)
     */
    private String useWinningTotal;
    /**
     * 特等奖名额(只有专业类型才有)
     */
    private String grandPrize;
    /**
     * 一等奖名额(只有专业类型才有)
     */
    private String firstPrize;
    /**
     * 二等奖名额(只有专业类型才有)
     */
    private String secondPrize;
    /**
     * 三等奖名额(只有专业类型才有)
     */
    private String thirdPrize;
}
