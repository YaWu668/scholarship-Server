package com.xk.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotNull;

/**
 * 答题卡表(AnswerSheet)DTO
 *
 * @author YaWu
 * @since 2024-12-15 00:00:18
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
public class AnswerSheetDto {
    //答题卡id
    @NotNull(message = "答题卡id不可为空")
    private Long answerSheetId;
    //试卷id
    @NotNull(message = "试卷id不可为空")
    private Long testPaperId;
    //学生的答案 单选题[1],多选题[2,3],判断题[0],没有答题就是null
    @NotNull(message = "答案不可为空")
    private String studentAnswer;
}
