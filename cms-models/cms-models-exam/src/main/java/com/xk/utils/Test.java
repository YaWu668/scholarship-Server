package com.xk.utils;

import cn.hutool.core.math.Calculator;
import cn.hutool.extra.expression.ExpressionUtil;
import cn.hutool.script.ScriptUtil;

public class Test {
    public static void main(String[] args) {
        Object result = ScriptUtil.eval("1+2*3"); // 得到 7
        System.out.println("计算结果: " + result);
    }
}
