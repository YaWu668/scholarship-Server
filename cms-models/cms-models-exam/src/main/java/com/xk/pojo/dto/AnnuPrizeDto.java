package com.xk.pojo.dto;


import com.xk.domain.query.PageQuery;
import com.xk.entity.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * 评奖年度Vo类
 *
 * @author yawu
 * @since 2025-03-18 16:34:34
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@lombok.experimental.Accessors(chain = true)
public class AnnuPrizeDto extends PageQuery {

   /**
    * 评奖年度名称
    */
    private String annuPrizeName;

}

