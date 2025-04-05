package com.xk.pojo.dto;

import cn.hutool.core.util.StrUtil;
import com.cms.common.core.exception.ServiceException;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 批量审核奖学金表
 */
@Data
public class BatchAuditDto {
    /**
     * 奖学金表id集合
     */
    @NotNull(message = "奖学金表id集合不能为空")
    @Size(min = 1,message = "奖学金表id集合不能为空")
    private List<Long> ids;
    /**
     *通过或者拒绝 , true 通过，false拒绝,如果是 状态:-2 和 状态 0 默认推进状态,但是都需要备注
     */
    @NotNull(message = "请选择通过或者拒绝")
    private Boolean status;

    /**
     * 备注 (驳回和推进状态时候需要的)
     */
//    @Length(min=3 ,max = 300,message = "备注长度范围3~300字符")
    private String remarks;


    public void checkRemark(){
        if(StrUtil.isBlank(this.remarks)){
            throw new ServiceException("备注不能为空");
        }
        //校验长度
        if( this.remarks.length() < 3||this.remarks.length()>300 ){
            throw new ServiceException("备注长度范围3~300字符");
        }
    }
}
