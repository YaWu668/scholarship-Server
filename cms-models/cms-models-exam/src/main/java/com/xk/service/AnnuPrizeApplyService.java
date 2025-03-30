package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xk.entity.AnnuPrizeApply;
import com.xk.enums.BaseGrades;
import com.xk.pojo.dto.ScoresImportDto;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;


/**
 * 奖学金申请表(AnnuPrizeApply)表服务接口
 *
 * @author yawu
 * @since 2025-03-15 13:35:48
 */
public interface AnnuPrizeApplyService extends IService<AnnuPrizeApply> {
    /**
     * 基础条件成绩的批量导入前的权限校验
     * @param file 文件
     * @param annuPrizeId 评奖年度id
     * @param baseGrades 要导入成绩类型
     * @return
     */
    List<ScoresImportDto> checkBatchImportBaseScore(MultipartFile file,Long annuPrizeId, BaseGrades baseGrades);

    /**
     * 基础条件的批量导入
     * @param dtoList 待导入的数据
     * @param annuPrizeId 评奖年度id
     * @param baseGrades 要导入成绩类型
     * @return
     */
    boolean batchImportBaseScore(List<ScoresImportDto> dtoList,Long annuPrizeId, BaseGrades baseGrades);

    /**
     * 获取基础成绩导入模板
     * @param response
     * @return
     */
    boolean getBaseScoreImportTemplate(HttpServletResponse response);
}

