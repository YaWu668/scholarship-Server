package com.xk.domain.dto;

import com.xk.domain.query.PageQuery;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotNull;

/**
 * 试卷表(TestPaper)分页查询DTO
 *
 * @author YaWu
 * @since 2024-12-14 23:54:32
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
public class TestPaperPageDto extends PageQuery {
    // 角色代号，1：学生，2：老师，3：管理员
    @NotNull(message = "角色代号不可为空")
    private Integer role;
    //年度表的id
    private Long yearTypeId;
    //用户姓名
    private String nickName;
    //学号，相当于用户名
    private String userName;
    // 是否合格，1表示合格 0表示不合格 , 1表示未提交结算
    private Integer isPass;
}
