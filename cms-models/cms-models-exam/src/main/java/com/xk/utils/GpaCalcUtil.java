package com.xk.utils;

import com.cms.common.core.exception.ServiceException;
import com.xk.entity.Scores;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class GpaCalcUtil {

    /**
     * 默认要求的成绩类别值：只有"正考"才参与计算
     */
    private static final String gradeCategoryVal = "正考";
    /**
     * 默认要求的是否计算学分积标志：只有"Y"才参与计算
     */
    private static final String isCreditCreditsVal = "Y";

    /**
     * 判断给定的成绩列表中是否存在低于60分的成绩
     * 此方法首先检查成绩列表是否为空或为null，如果是，则返回false
     * 接着，它会过滤成绩列表，仅保留符合特定类别和学分要求的成绩
     * 最后，检查过滤后的成绩列表中是否有成绩低于60分，如果有，则返回true，否则返回false
     *
     * @param scoresList 成绩列表，用于检查是否存在低于60分的成绩
     * @return 如果存在低于60分的成绩，则返回true；否则返回false
     */
    public static boolean isFAIL(List<Scores> scoresList){
        // 检查成绩列表是否为空或为null
        if (scoresList == null || scoresList.isEmpty()){
            return false;
        }

        // 过滤成绩列表，仅保留符合特定类别和学分要求的成绩
        List<Scores> collect = scoresList.stream()
                .filter(e -> e.getGradeCategory().equals(gradeCategoryVal))
                .filter(e -> e.getIsCreditCredits().equals(isCreditCreditsVal))
                .collect(Collectors.toList());

        // 检查过滤后的成绩列表中是否有成绩低于60分
        return scoresList.stream()
                .map(Scores::getScores)
                .map(e-> parseScore(e)) // 解析分数字符串为 BigDecimal
                .anyMatch(score -> score.compareTo(new BigDecimal("60")) < 0);
    }

    private static BigDecimal parseScore(String scoreStr) {
        try {
            return new BigDecimal(scoreStr.trim()); // 去除空格并转换为 BigDecimal
        } catch (NumberFormatException e) {
            throw new ServiceException("分数解析异常,请联系管理员");
        }
    }

    /**
     * 计算学分绩，并先将计算结果保留三位小数（四舍五入），
     * 再将中间结果四舍五入到保留两位小数。
     * 学分绩 = ∑(学分 × 成绩) / ∑(学分)
     * 仅当 gradeCategory == "正考" 且 isCreditCredits == "Y" 时才参与计算
     *
     * @param scoresList QScores列表
     * @return 保留两位小数的学分绩，若无符合条件的课程则返回 0.00
     */
    public static BigDecimal calculateGpaRoundThirdDigit(List<Scores> scoresList) {
        // 判断成绩列表是否为空或无数据，若为空，返回0.00
        if (scoresList == null || scoresList.isEmpty()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal sumCreditTimesScore = BigDecimal.ZERO;
        BigDecimal sumCredit = BigDecimal.ZERO;
        // 遍历成绩列表，计算学分绩的分子和分母
        for (Scores qScores : scoresList) {
            // 仅计算符合特定条件的成绩
            if (gradeCategoryVal.equals(qScores.getGradeCategory())
                    && isCreditCreditsVal.equals(qScores.getIsCreditCredits())) {
                BigDecimal credit = parseToBigDecimal(qScores.getCredits());
                BigDecimal score = parseToBigDecimal(qScores.getScores());
                // 忽略无效的成绩或学分数据
                if (credit == null || score == null) {
                    continue;
                }
                // 累加学分 × 成绩的值
                sumCreditTimesScore = sumCreditTimesScore.add(credit.multiply(score));
                // 累加学分
                sumCredit = sumCredit.add(credit);
            }
        }
        // 如果总学分为0，返回0.00
        if (sumCredit.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        // 先计算出中间值，保留3位小数（四舍五入）
        BigDecimal intermediateGpa = sumCreditTimesScore.divide(sumCredit, 3, RoundingMode.HALF_UP);
        // 最后将结果四舍五入保留2位小数
        return intermediateGpa.setScale(2, RoundingMode.HALF_UP);
    }
    /**
     * 计算学分绩 <br>
     * 学分绩 = ∑(学分 × 成绩) / ∑(学分)<br>
     * 1. 仅当 gradeCategory == "正考" 且 isCreditCredits == "Y" 时才参与计算<br>
     * 2. 保留两位小数<br>
     *
     * @param scoresList QScores列表
     * @return 保留两位小数的学分绩，若无符合条件的课程则返回 0.00
     */
    public static BigDecimal calculateGpa(List<Scores> scoresList) {
        if (scoresList == null || scoresList.isEmpty()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        // 分子：∑(学分 × 成绩)
        BigDecimal sumCreditTimesScore = BigDecimal.ZERO;
        // 分母：∑(学分)
        BigDecimal sumCredit = BigDecimal.ZERO;

        for (Scores qScores : scoresList) {
            // 仅当满足“正考” & “Y”时才参与计算
            if (gradeCategoryVal.equals(qScores.getGradeCategory())
                    && isCreditCreditsVal.equals(qScores.getIsCreditCredits())) {
                // 尝试转换学分
                BigDecimal credit = parseToBigDecimal(qScores.getCredits());
                // 尝试转换成绩
                BigDecimal score = parseToBigDecimal(qScores.getScores());

                // 跳过空或非数字的情况
                if (credit == null || score == null) {
                    continue;
                }

                // 累加
                sumCreditTimesScore = sumCreditTimesScore.add(credit.multiply(score));
                sumCredit = sumCredit.add(credit);
            }
        }

        // 若总学分为0，则直接返回0.00，避免除数为0
        if (sumCredit.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        // 计算学分绩
        BigDecimal gpa = sumCreditTimesScore.divide(sumCredit, 2, RoundingMode.HALF_UP);
        return gpa;
    }

    /**
     * 可根据需要，提供对字符串->BigDecimal的转换，并做安全处理
     *
     * @param val 字符串
     * @return 转换后的 BigDecimal，若无法转换则返回 null
     */
    private static BigDecimal parseToBigDecimal(String val) {
        if (val == null || val.trim().isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(val.trim());
        } catch (NumberFormatException e) {
            // 遇到非数值字符串，可记录日志或直接返回null
            return null;
        }
    }



    public static void main(String[] args) {
        List<Scores> list = new ArrayList<>();

        Scores s1 = new Scores();
        s1.setGradeCategory("正考");
        s1.setIsCreditCredits("Y");
        s1.setCredits("3");
        s1.setScores("90");

        Scores s2 = new Scores();
        s2.setGradeCategory("正考");
        s2.setIsCreditCredits("Y");
        s2.setCredits("2");
        s2.setScores("80");

        Scores s3 = new Scores();
        s3.setGradeCategory("重修");
        s3.setIsCreditCredits("Y");
        s3.setCredits("2");
        s3.setScores("75");

        list.add(s1);
        list.add(s2);
        list.add(s3);

        // 只计算正考 + Y
        // sumCreditTimesScore = 3*90 + 2*80 = 270 + 160 = 430
        // sumCredit = 3 + 2 = 5
        // GPA = 430 / 5 = 86.00
        System.out.println("GPA = " + GpaCalcUtil.calculateGpa(list));
    }


}
