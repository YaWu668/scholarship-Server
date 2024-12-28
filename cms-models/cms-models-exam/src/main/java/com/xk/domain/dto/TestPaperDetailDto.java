package com.xk.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotNull;

/**
 * 试卷表详情(TestPaper)查询DTO
 *
 * @author YaWu
 * @since 2024-12-14 23:54:32
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
public class TestPaperDetailDto {
    //角色代码
    @NotNull(message = "角色代码不能为空，1学生，2老师，3管理员")
    private Integer role;
    //试卷表id
    @NotNull(message = "试卷表id不可以为空")
    private Long testPaperId;
}
