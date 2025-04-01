package com.xk.config;

import com.cms.common.core.exception.ServiceException;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.regex.Pattern;

/**
 * 奖学金的配置
 */
@Data
@Component
@RefreshScope
@RequiredArgsConstructor
@ConfigurationProperties(prefix = "scholarship.config")
public class ScholarshipConfig {
    /**
     * 德育分合格线 合格线 85分
     */
    private String moralEducationPoints;
    /**
     * 体测成绩 60
     */
    private String physicalTestScores;

    /**
     * 学院的获奖人数为在校生总人数的 20%
     */
    private String collegeTotal;
    /**
     * 同年级同专业在校生总人数的 20%
     */
    private String total;
    /**
     * 特等奖不超过同年级同专业学生获奖人数的 2%
     */
    private String topGrade;
    /**
     * 一等奖不超过同年级同专业学生获奖人数的 6%，
     */
    private String firstPrize;
    /**
     * 二等奖不超过同年级同专业学生获奖人数的 15%，
     */
    private String accessit;


    @PostConstruct
    public void validateConfig() {

        if(moralEducationPoints == null){
            throw new ServiceException("奖学金配置项:scholarship.config.moralEducationPoints,德育分合格线不能为空，请检查 Nacos 配置，请联系管理员");
        } else if (!isValidScore(moralEducationPoints)) {
            throw new ServiceException("奖学金配置项:scholarship.config.moralEducationPoints,德育分合格线格式不正确，请检查 Nacos 配置，请联系管理员");
        }
        if(physicalTestScores == null){
            throw new ServiceException("奖学金配置项:scholarship.config.physicalTestScores,体测成绩不能为空，请检查 Nacos 配置，请联系管理员");
        } else if (!isValidScore(physicalTestScores)) {
            throw new ServiceException("奖学金配置项:scholarship.config.physicalTestScores,体测成绩格式不正确，请检查 Nacos 配置，请联系管理员");
        }


        if(collegeTotal == null){
            throw new ServiceException("奖学金配置项:scholarship.config.collegeTotal,学院获奖人数为校内总人数不能为空，请检查 Nacos 配置，请联系管理员");
        }else if(!isValidPercent(collegeTotal)){
            throw new ServiceException("奖学金配置项:scholarship.config.collegeTotal,学院获奖人数为校内总人数格式不正确，请检查 Nacos 配置，请联系管理员");
        }

        if(total == null){
            throw new ServiceException("奖学金配置项:scholarship.config.total,同年级同专业在校生总人数不能为空，请检查 Nacos 配置，请联系管理员");
        }else if(!isValidPercent(total)){
            throw new ServiceException("奖学金配置项:scholarship.config.total,同年级同专业在校生总人数格式不正确，请检查 Nacos 配置，请联系管理员");
        }

        if(topGrade == null){
            throw new ServiceException("奖学金配置项:scholarship.config.topGrade,特等奖不超过同年级同专业学生获奖人数不能为空，请检查 Nacos 配置，请联系管理员");
        }else if(!isValidPercent(topGrade)){
            throw new ServiceException("奖学金配置项:scholarship.config.topGrade,特等奖不超过同年级同专业学生获奖人数格式不正确，请检查 Nacos 配置，请联系管理员");
        }

        if(firstPrize == null){
            throw new ServiceException("奖学金配置项:scholarship.config.firstPrize,一等奖不超过同年级同专业学生获奖人数不能为空，请检查 Nacos 配置，请联系管理员");
        }else if(!isValidPercent(firstPrize)){
            throw new ServiceException("奖学金配置项:scholarship.config.firstPrize,一等奖不超过同年级同专业学生获奖人数格式不正确，请检查 Nacos 配置，请联系管理员");
        }

        if(accessit == null){
            throw new ServiceException("奖学金配置项:scholarship.config.accessit,二等奖不超过同年级同专业学生获奖人数不能为空，请检查 Nacos 配置，请联系管理员");
        }else if(!isValidPercent(accessit)){
            throw new ServiceException("奖学金配置项:scholarship.config.accessit,二等奖不超过同年级同专业学生获奖人数格式不正确，请检查 Nacos 配置，请联系管理员");
        }
    }

    private static final String SCORE_REGEX = "^(100(\\.0{1,2})?|\\d{1,2}(\\.\\d{1,2})?)$";

    /**
     * 正则表达式校验分数 0~100
     * @param score
     * @return true：验证成功，false：验证失败
     */
    public static boolean isValidScore(String score) {
        return Pattern.matches(SCORE_REGEX, score);
    }

    /**
     * 定义正则表达式
     */
    private static final String PERCENT_REGEX = "^(\\d{1,2}|\\d{1,2}\\.\\d|0\\.\\d)%$|^100%$";
    private static final Pattern PATTERN = Pattern.compile(PERCENT_REGEX);

    /**
     * 方法：验证百分比格式
     * @param input 输入的百分比字符串
     * @return true：验证成功，false：验证失败
     */
    public static boolean isValidPercent(String input) {
        return PATTERN.matcher(input).matches();
    }
}
