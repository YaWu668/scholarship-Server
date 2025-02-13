package com.xk.domain.vo;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * 练习题
 *
 * @author YaWu
 * @since 2024-12-14 23:58:07
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("t_question_bank")
public class PracticeVO {
    /**
     * 题目类型: 示例1.单选题 2.多选题 3.判断题
     */
    private Long questionType;
    /**
     * 正确答案 示例, 0表示A , 1表示B , 2表示C ,  3表示D, 判断题,  0表示对, 1表示错, 存储格式,:单选题[1], 多选题[0, 2, 3], 判断题[0]
     */
    private List<String> correctArr;
    /**
     * 题目内容
     */
    private String textContext;
    /**
     * 题目选修, 使用数组存储 ["A.选项1", "B.选项2","C.选项3", "D.选项4"]
     */
    private List<String> arrOptionsArr;

}
