package com.xk.domain.vo;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.Date;

/**
 * 年度表(YearTypeVo)表实体类
 *
 * @author YaWu
 * @since 2024-12-14 23:52:47
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
public class YearTypeVo {
    //年度表的id
    private Long yearTypeId;
    //年度表的名字
    private String yearTypeName;
    //开始考试时间
    private String beginTime;
    //结束考试时间
    private String endTime;
    //备注
    private String remark;
    //创建时间
    private String createTime;
    //更新时间有数据修改会自动更新
    private String updateTime;
}
