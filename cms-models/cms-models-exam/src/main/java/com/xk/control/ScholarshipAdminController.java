package com.xk.control;

import com.cms.common.core.web.domain.Response;
import com.cms.common.log.annotation.Log;
import com.cms.common.log.enums.BusinessType;
import com.xk.pojo.dto.*;
import com.xk.service.AnnuHeadCountService;
import com.xk.service.AnnuPrizeApplyService;
import com.xk.service.AnnuPrizeService;
import com.xk.service.CollegeClassService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * 奖学金的管理员控制层
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/scholarship/admin")
public class ScholarshipAdminController {
    /**
     * 学院结构服务
     */
    private final CollegeClassService collegeClassService;
    /**
     * 评奖年度服务
     */
    private final AnnuPrizeService annuPrizeService;
    /**
     * 年度人数表
     */
    private final AnnuHeadCountService annuHeadCountService;
    /**
     * 奖学金申请表服务
     */
    private final AnnuPrizeApplyService annuPrizeApplyService;


    /**
     * 根据id集合批量审核奖学金表
     */
    @PutMapping("/batchAudit")
    @Log(title = "批量审核奖学金表", businessType = BusinessType.UPDATE)
    public Response<?> batchAudit(@Valid @RequestBody BatchAuditDto dto) {
        return annuPrizeApplyService.batchAudit(dto) ? Response.success("修改成功") : Response.error("修改失败");
    }


    /**
     * 创建评奖年度,过程会  0.创建评奖年,正常参数校验  1.创建年度人数表  2.创建年度人数表,根据选择年级进行创建,从专业进行一级到学院  3.创建申请表
     */
    @PostMapping("/createAnnuPrize")
    @Log(title = "创建评奖年度", businessType = BusinessType.INSERT)
    public Response<?> createAnnuPrize(@Valid @RequestBody CreateAnnuPrize request) {
        return annuPrizeService.createAnnuPrize(request) ? Response.success("创建成功") : Response.error("创建失败");
    }

    /**
     * 创建节点,如果有父节点话,子节点必须存在
     * @param request 请求体
     * @return
     */
    @PostMapping("/createNode")
    @Log(title = "创建节点", businessType = BusinessType.INSERT)
    public Response<?> createNode(@Valid @RequestBody NodeCreateRequest request) {
        return collegeClassService.createNode(request)? Response.success("创建成功") : Response.error("创建失败");

    }

    /**
     * 删除节点（需无子节点且无人员绑定）
     * @param nodeId 要删除的节点ID
     * @return 操作结果
     */
    @DeleteMapping("/deleteNode/{nodeId}")
    @Log(title = "删除节点", businessType = BusinessType.DELETE)
    public Response<?> deleteNode(@PathVariable Long nodeId) {
        return collegeClassService.deleteNode(nodeId) > 0 ? Response.success("删除成功") : Response.error("删除失败");
    }
    /**
     * 修改节点
     */
    @PutMapping("/updateNode")
    @Log(title = "修改节点", businessType = BusinessType.UPDATE)
    public Response<?> updateNode(@Valid @RequestBody NodeUpdateRequest request) {
        return collegeClassService.updateNode(request) ? Response.success("修改成功") : Response.error("修改失败");
    }

    /**
     * 修改年度
     */
    @PutMapping("/updateAnnuPrize")
    @Log(title = "修改评奖年度", businessType = BusinessType.UPDATE)
    public Response<?> updateAnnuPrize(@Valid @RequestBody UpdateAnnuPrize request) {
        return annuPrizeService.updateAnnuPrize(request) ? Response.success("修改成功") : Response.error("修改失败");
    }

    /**
     * 修改节点年度人数(修改管理员)
     */
    @PutMapping("/updateNodeYearlyNumber")
    @Log(title = "修改节点年度人数", businessType = BusinessType.UPDATE)
    public Response<?> updateNodeYearlyNumber(@Valid @RequestBody UpdateNodeYearlyNumber request) {
        return collegeClassService.updateNodeYearlyNumber(request) ? Response.success("修改成功") : Response.error("修改失败");
    }

    /**
     * 根据id删除评奖年度
     * @param annuPrizeId
     * @return
     */
    @Log(title = "根据id删除评奖年度", businessType = BusinessType.DELETE)
    @DeleteMapping("/deleteAnnuPrize")
    public Response deleteAnnuPrize(Long annuPrizeId) {
        return annuPrizeService.deleteAnnuPrize(annuPrizeId) ? Response.success("删除成功") : Response.error("删除失败");
    }

    /**
     * 根据用户id和学院id解除学院管理员的绑定关系
     * @param userId 用户id
     * @param collegeClassId 学院id
     * @return
     */
    @DeleteMapping("/deleteInstitute")
    @Log(title = "根据用户id和学院id解除学院管理员的绑定关系", businessType = BusinessType.DELETE)
    public Response deleteInstitute(Long userId, Long collegeClassId) {
        return collegeClassService.deleteInstitute(userId , collegeClassId) ? Response.success("解绑成功") : Response.error("解绑失败");
    }


}
