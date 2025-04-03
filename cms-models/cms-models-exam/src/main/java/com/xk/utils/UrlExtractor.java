package com.xk.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UrlExtractor {
    // 匹配http/https协议的URL正则表达式
    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s]+");

    /**
     * 从输入字符串中提取所有URL
     * @param input 包含URL的原始字符串
     * @return 提取到的URL列表
     */
    public static List<String> extractUrls(String input) {
        List<String> urls = new ArrayList<>();
        if (input == null || input.isEmpty()) {
            return urls;
        }

        // 支持不同操作系统的换行符
        String[] lines = input.split("\\r?\\n");

        for (String line : lines) {
            String trimmedLine = line.trim();
            Matcher matcher = URL_PATTERN.matcher(trimmedLine);

            // 每行查找第一个匹配的URL
            if (matcher.find()) {
                // 去除URL末尾可能存在的标点符号
                String url = cleanUrl(matcher.group());
                urls.add(url);
            }
        }
        return urls;
    }

    /**
     * 清理URL末尾的非URL字符（如：,.;等）
     * @param rawUrl 原始URL
     * @return 清理后的URL
     */
    private static String cleanUrl(String rawUrl) {
        int lastValidIndex = rawUrl.length() - 1;
        while (lastValidIndex >= 0) {
            char c = rawUrl.charAt(lastValidIndex);
            if (Character.isLetterOrDigit(c) || c == '/' || c == '_' || c == '-' || c == '?') {
                break;
            }
            lastValidIndex--;
        }
        return rawUrl.substring(0, lastValidIndex + 1);
    }
    public static void main(String[] args) {
        String input = "介绍：https://1500032488.vod-qcloud.com/43b8d2c9vodtranscq1500032488/cb334e961397757895911151972/v.f100020.mp4\n" +
                "直播课：https://1500032488.vod-qcloud.com/43b8d2c9vodtranscq1500032488/7e6fc9511397757895910182226/v.f100020.mp4\n" +
                "真题考场：https://1500032488.vod-qcloud.com/43b8d2c9vodtranscq1500032488/af0061fc1397757895907232793/v.f100020.mp4\n" +
                "在线模考：https://1500032488.vod-qcloud.com/43b8d2c9vodtranscq1500032488/6b6bb5b41397757895906640333/v.f100020.mp4\n" +
                "有志题海：https://1500032488.vod-qcloud.com/43b8d2c9vodtranscq1500032488/5d70261d1397757895906046963/v.f100020.mp4\n" +
                "有志闪卡：https://1500032488.vod-qcloud.com/43b8d2c9vodtranscq1500032488/1076f8d31397757895905048700/v.f100020.mp4\n" +
                "有志单词：https://1500032488.vod-qcloud.com/43b8d2c9vodtranscq1500032488/00b80ad81397757895908444207/v.f100020.mp4\n" +
                "线上作业：https://1500032488.vod-qcloud.com/43b8d2c9vodtranscq1500032488/af005d5a1397757895907232665/v.f100020.mp4\n" +
                "线上课程：https://1500032488.vod-qcloud.com/43b8d2c9vodtranscq1500032488/52a374a51397757895909681990/v.f100020.mp4\n" +
                "每日一练：https://1500032488.vod-qcloud.com/43b8d2c9vodtranscq1500032488/7e71fef31397757895910186314/v.f100020.mp4\n";
        List<String> urls = extractUrls(input);
        for (String url : urls) {
            System.out.println(url+"\n");
        }
    }
}
