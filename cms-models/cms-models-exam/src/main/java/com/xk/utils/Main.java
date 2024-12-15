package com.xk.utils;

import cn.hutool.core.date.DateUtil;
import cn.hutool.json.JSONUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class Main {
    public static void main(String[] args) {
        String jsonString = "[\"A.选项1\", \"B.选项2\",\"C.选项3\", \"D.选项4\"]";
        List<String> optionsList = JSONUtil.toList(jsonString, String.class);

        // 打印结果以验证
        System.out.println(optionsList);
    }
}
