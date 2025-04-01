package com.xk.enums;

// 不合格原因枚举类
public enum ErrorType {
    LOW_MORAL("德育分低于合格线"),
    LOW_PHYSICAL("体测成绩低于合格线"),
    LOW_MANUAL("学手册分数低于合格线"),
    FAIL("存在挂科记录"),
    DISCIPLINARY("存在违规记录");

    private final String message;

    ErrorType(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
