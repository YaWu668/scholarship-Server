package com.xk.entity;

/**
 * 分数校验
 */
public enum ScoreEnum {
    不及格("不及格", 45),
    及格("及格", 65),
    中("中", 75),
    良("良", 85),
    优("优", 95);

    private final String text;
    private final int score;

    ScoreEnum(String text, int score) {
        this.text = text;
        this.score = score;
    }

    public String getText() {
        return text;
    }

    public int getScore() {
        return score;
    }

    // 根据传入的文本获取枚举对象
    public static ScoreEnum fromText(String text) {
        for (ScoreEnum s : ScoreEnum.values()) {
            if (s.getText().equals(text)) {
                return s;
            }
        }
        return null;
    }
}

