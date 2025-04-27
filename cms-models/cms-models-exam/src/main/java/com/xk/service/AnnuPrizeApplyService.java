package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xk.domain.dto.CorrectionScoreApprovalDto;
import com.xk.domain.dto.DisciplinaryImportDto;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.dto.RequestCorrectionScoreDto;
import com.xk.entity.AnnuPrizeApply;
import com.xk.enums.BaseGrades;
import com.xk.pojo.dto.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.util.List;
import java.util.Map;


/**
 * 奖学金申请表(AnnuPrizeApply)表服务接口
 *
 * @author yawu
 * @since 2025-03-15 13:35:48
 */
public interface AnnuPrizeApplyService extends IService<AnnuPrizeApply> {
    /**
     * 批量审核奖学金申请表
     * @param dto
     * @return
     */
    boolean batchAudit( BatchAuditDto dto);
    /**
     * 根据评奖年度id导入课程成绩(会动态计算学分积)
     * @param file 文件
     * @param annuPrizeId 评奖年度id
     * @return
     */
    List<CountScoresImportDto> checkBatchImportScore(@Valid MultipartFile file, Long annuPrizeId);

    /**
     * 获取基础成绩导入模板
     * @param response
     * @return
     */
    boolean getBatchImportScoreTemplate(HttpServletResponse response);

    /**
     * 违纪情况的批量导入前的校验
     * @param file 文件
     * @param annuPrizeId 评奖年度id
     * @return
     */
    List<DisciplinaryImportDto> checkDisciplinaryImport(MultipartFile file, Long annuPrizeId);

    /**
     * 违纪情况的批量导入
     * @param dtoList 导入的数据
     * @param annuPrizeId 评奖年度id
     * @return
     */
    boolean batchImportDisciplinary(List<DisciplinaryImportDto> dtoList, Long annuPrizeId);

    /**
     * 获取违纪情况批量导入模板
     * @param response
     * @return
     */
    boolean getImportDisciplinaryTemplate(HttpServletResponse response);

    /**
     * 根据评奖年度id导入课程成绩(会动态计算学分积)
     * @param dtoList 待导入的数据
     * @param annuPrizeId 评奖年度id
     * @return
     */
    boolean batchImportScore(List<CountScoresImportDto> dtoList, Long annuPrizeId);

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

    /**
     * 根据id删除成绩表
     * @param id 成绩id
     * @return
     */
    boolean deleteScoreById(Long id);

    /**
     * 根据年度id获取自己的奖学金申请记录
     * @param dto
     * @return
     */
    PageDTO<Map<String, Object>> getAnnuPrizeApplyList(StudentAnnuPrizeApplyDto dto);

    /**
     * 提交申请
     * @param id
     * @return
     */
    boolean submitApply(Long id);

    /**
     * 申请修改成绩
     * @param dto
     * @return boolean
     */
    boolean requestCorrectionScore(RequestCorrectionScoreDto dto);

    /**
     * 审核修改成绩申请（只有教师角色可操作）
     * @param dto
     * @return boolean
     */
    boolean CorrectionScoreApproval(CorrectionScoreApprovalDto dto);
}

