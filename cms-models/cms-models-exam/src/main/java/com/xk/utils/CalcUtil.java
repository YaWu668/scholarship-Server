package com.xk.utils;

import cn.hutool.script.ScriptUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class CalcUtil {

    /**
     * 计算数学表达式，支持普通计算和百分数计算。
     * @param expression 数学表达式，例如 "1+2*3", "200*50%", "50%+25%"
     * @return 计算结果
     */
    public static BigDecimal eval(String expression) {
        // 处理百分数，将 "数字%" 替换成 "(数字/100)"
        if(expression.contains("%")){
            expression = expression.replaceAll("(\\d+(?:\\.\\d+)?)%", "($1/100)");
        }
        return new BigDecimal(ScriptUtil.eval(expression).toString());
    }

    /**
     * 计算数学表达式，并将结果进行四舍五入处理
     * @param expression 数学表达式，例如 "1+2*3", "200*50%", "50%+25%"
     * @param scale 保留的小数位数
     * @return 四舍五入后的计算结果 BigDecimal
     */
    public static BigDecimal evalRound(String expression, int scale) {
        BigDecimal result = eval(expression);
        return result.setScale(scale, RoundingMode.HALF_UP);
    }

    /**
     * 计算数学表达式，并将结果进行四舍五入处理,默认不保留小数位数
     * @param expression 数学表达式，例如 "1+2*3", "200*50%", "50%+25%"
     * @return 四舍五入后的计算结果 BigDecimal
     */
    public static BigDecimal evalRound(String expression){
        return evalRound(expression,0);
    }

    public static void main(String[] args) {
        System.out.println("1+2*3 = " + evalRound("1+2*3"));         // 输出 7
        System.out.println("50%+25% = " + evalRound("25.5%+25.5%"));         // 输出  0.51
        System.out.println("200*50% = " + evalRound("200*1.1%"));         // 输出 2.2

        System.out.println(CalcUtil.evalRound("200*50%")); //100.0

    }

}
