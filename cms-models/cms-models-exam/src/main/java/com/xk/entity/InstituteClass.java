package com.xk.entity;



import java.io.Serializable;
import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import com.baomidou.mybatisplus.annotation.*;
import lombok.NoArgsConstructor;

/**
 * 学院人和学院的关系表 实体类
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("t_institute_class")
public class InstituteClass extends BaseEntity implements Serializable {
    private static final long serialVersionUID = -1L;

        /**
     * 学院人员的id
     */
    private Long userId;
        /**
     * 学院的id
     */
    private Long collegeClassId;

}
