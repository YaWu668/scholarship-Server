package com.xk.enums;

import com.xk.entity.Scores;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 不及格:45 及格:65 中:75 良:85 优:95
 */
@Getter
@AllArgsConstructor
public enum ScoresSrtType {
    gifted("95","优"),
    excellent("85","良"),
    good("75","中"),
    pass("65","及格"),
    fail("40","不及格");

    private final String score;
    private final String description;
    public static ScoresSrtType fromScore(String description) {
        for (ScoresSrtType value : values()) {
            if (value.getDescription().equals(description)) {
                return value;
            }
        }
        return null;
    }
}
