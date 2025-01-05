package com.xk.domain.dto;

import com.xk.domain.query.PageQuery;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 考试资格Dto类
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExamEligibilityDto extends PageQuery {
    //用户账号, (学生就学号, 老师就是工号)
    private String userName;
    //用户姓名,学生姓名或者教师姓名
    private String nickName;
    //年度表的名字
    private String yearTypeName;
}
