package com.xk.control;

import com.cms.common.core.web.controller.BaseController;
import com.cms.common.core.web.domain.Response;
import com.cms.common.core.web.page.TableDataInfo;
import com.cms.common.log.annotation.Log;
import com.cms.common.log.enums.BusinessType;
import com.xk.domain.dto.CorrectionScoreApprovalDto;
import com.xk.domain.dto.DisciplinaryImportDto;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.dto.RequestCorrectionScoreDto;
import com.xk.domain.vo.TreeNodeUserVO;
import com.xk.entity.AnnuHeadCount;
import com.xk.entity.AnnuPrizeApply;
import com.xk.enums.BaseGrades;
import com.xk.enums.NodeType;
import com.xk.pojo.TreeNode;
import com.xk.pojo.dto.*;
import com.xk.pojo.vo.AnnuPrizeVo;
import com.xk.service.AnnuPrizeApplyRankService;
import com.xk.service.AnnuPrizeApplyService;
import com.xk.service.AnnuPrizeService;
import com.xk.service.CollegeClassService;
import com.xk.entity.AnnuPrizeApplyRank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import javax.validation.constraints.Pattern;
import java.util.List;
import java.util.Map;

/**
 * 学校操作控制器,基本属于公共
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/school")
public class SchoolController extends BaseController {
    /**
     * 学院结构服务
     */
    private final CollegeClassService collegeClassService;
    /**
     * 评奖年度服务
     */
    private final AnnuPrizeService annuPrizeService;
    /**
     * 申请表
     */
    private final AnnuPrizeApplyService annuPrizeApplyService;
    /**
     * 获取学校树形结构,老师,管理员,学院可以使用
     */
    @GetMapping("/treeList")
    @Log(title = "获取学校结构列表", businessType = BusinessType.OTHER)
    public Response<List<TreeNode>> list() {
        return Response.success(collegeClassService.getTreeNode());
    }

    /**
     * 根据账号和名字进行模糊搜索用户(权限范围学生除外)
     * @param userName 账号
     * @param nickName 姓名
     * @return
     */
    @GetMapping("/selectUser")
    @Log(title = "全结构表搜索用户(特例:结构表绑定)", businessType = BusinessType.OTHER)
    public Response<TableDataInfo<TreeNodeUserVO>> selectUser(String userName, String nickName) {
        this.startPage();
        List<TreeNodeUserVO> list= collegeClassService.selectUser(userName, nickName);
        return this.getDataTable(list);
    }

    /**
     * 根据节点id进行查询用户
     * @param nodeId 节点id
     * @param nodeType 节点类型,只能C和G类型
     * @param userName 账号搜索
     * @param nickName 名字搜索
     * @return 用户列表
     */
    @GetMapping("/listUsersByNode")
    @Log(title = "某一个节点搜索用户列表(特例:结构表绑定)", businessType = BusinessType.OTHER)
    public Response<TableDataInfo<TreeNodeUserVO>> listUsersByNode(
            @RequestParam Long nodeId,
            @RequestParam @Pattern(regexp = "[CG]", message = "节点类型只能是C或G") String nodeType,
            @RequestParam(required = false) String userName,
            @RequestParam(required = false) String nickName
    ) {
        //权限校验
        collegeClassService.checkListUsersByNode(nodeId,
                NodeType.fromCode(nodeType)
                , userName, nickName);
        this.startPage();
        List<TreeNodeUserVO> list = collegeClassService
                .listUsersByNode(nodeId,
                        NodeType.fromCode(nodeType)
                        , userName, nickName);
        return this.getDataTable(list);
    }
    //todo 权限不一定,问辅导员
    /**
     * 人员批量绑定组织,可以绑定学院管理员,学生,老师 (权限范围:学生之外的角色)<br>
     *
     * 只有存在对应角色才可以进行绑定
     * @param file 文件
     * @param type 学院(college)/老师(teacher)/学生(student)
     * @return
     */
    @PostMapping("/batchBinding")
    @Log(title = "批量绑定组织", businessType = BusinessType.OTHER)
    public Response<?> batchBinding(@Valid @RequestPart("file") MultipartFile file, @Pattern(regexp = "[college|teacher|student]", message = "类型参数错误") String type){
        return collegeClassService.batchBinding(file, type) ? Response.success("导入成功") : Response.error("导入失败");
    }
    /**
     * 获取批量导入组织模板
     */
    @GetMapping("/getBatchBinding")
    @Log(title = "获取批量导入组织模板", businessType = BusinessType.OTHER)
    public Response<?> getBatchBinding(HttpServletResponse response){
        return collegeClassService.getBatchBinding(response)? Response.success("获取成功") : Response.error("获取失败");
    }


    /**
     * 传入节点id获取当前节点下面绑定学生总人<br>
     * 权限(学生除外)
     * @param nodeId 节点id
     * @param nodeType 节点类型: C:学院,Y:年级,M:专业,G:班级
     * @return
     */
    @GetMapping("/getStudentCountByNodeId")
    @Log(title = "获取当前节点下面绑定学生总人", businessType = BusinessType.OTHER)
    public Response<Long> getStudentCountByNodeId(Long nodeId,String nodeType){
        return Response.success(collegeClassService.getStudentCountByNodeId(nodeId,NodeType.fromCode(nodeType)));
    }

    /**
     * 获取评奖人数node节点,获取树结构节点 (不包含班级节点) <br>
     */
    @GetMapping("/getAwardsNumberNode")
    @Log(title = "获取评奖人数node节点", businessType = BusinessType.OTHER)
    public Response<List<TreeNode>> getAwardsNumberNode(Long annuPrizeId){
        return Response.success(collegeClassService.getAwardsNumberNode(annuPrizeId));
    }

    /**
     * 根据节点id和年度id获取,当前节点设置年度人数<br>
     * 权限(学生除外)
     */
    @GetMapping("/selecyYearlyNumberByNodeIdAndYearlyId")
    @Log(title = "根据节点id和年度id获取,当前节点设置年度人数", businessType = BusinessType.OTHER)
    public Response<AnnuHeadCount> selecyYearlyNumberByNodeIdAndYearlyId(Long nodeId, Long yearlyId){
        return Response.success(collegeClassService.selecyYearlyNumberByNodeIdAndYearlyId(nodeId,yearlyId));
    }

    /**
     * 获取评奖年度列表(分页)
     */
    @GetMapping("/getAnnuPrizeList")
    @Log(title = "获取评奖年度列表", businessType = BusinessType.OTHER)
    public Response<PageDTO<AnnuPrizeVo>> getYearlyList(AnnuPrizeDto dto){
        return Response.success(annuPrizeService.getAnnuPrizeList(dto));
    }

    /**
     * 根据节点id点和评奖年度id进行查询成绩排名(学生除外)
     */
    @GetMapping("/getMajorRanking")
    @Log(title = "根据专业节点和评奖年度id进行查询成绩排名", businessType = BusinessType.OTHER)
    public Response<PageDTO<AnnuPrizeApplyRank>> getMajorRanking(MajorRanDto dto){
        return Response.success(collegeClassService.getMajorRanking(dto));
    }


    /**
     * 基础分数批量导入,4级,平均英语成绩,体测,德育分(已经写好权限校验)
     * @param file 导入文件,
     * @param annuPrizeId 评奖年度id
     * @param type 导入类型: 1代表英语4级(如果比用户表的大就修改用户表的,反之不修改),2代表平均英语成绩,3代表体测,4代表德育分
     * @return
     */
    @PostMapping("/batchImportBaseScore")
    @Log(title = "基础分数批量导入", businessType = BusinessType.OTHER)
    public Response<?> batchImportBaseScore( @Valid @RequestPart("file") MultipartFile file,Long annuPrizeId,Integer type){
        //1.权限校验和数据校验
        List<ScoresImportDto> dtoList = annuPrizeApplyService.checkBatchImportBaseScore(file, annuPrizeId, BaseGrades.fromCode(type));
        //2.导入成绩
        return annuPrizeApplyService.batchImportBaseScore( dtoList, annuPrizeId,BaseGrades.fromCode(type))? Response.success("导入成功") : Response.error("导入失败");
    }

    /**
     * 获取基础分数批量导入的模板
     */
    @GetMapping("/getBaseScoreImportTemplate")
    @Log(title = "获取基础分数批量导入的模板", businessType = BusinessType.OTHER)
    public Response<?> getBaseScoreImportTemplate(HttpServletResponse response){
        return annuPrizeApplyService.getBaseScoreImportTemplate(response)? Response.success("获取成功") : Response.error("获取失败");
    }


    /**
     * 根据评奖年度id导入课程成绩(会动态计算学分积和判断是否挂科)(已经写好权限校验)
     */
    @PostMapping("/batchImportScore")
    @Log(title = "根据评奖年度id导入课程成绩", businessType = BusinessType.OTHER)
    public Response<?> batchImportScore( @RequestPart("file") MultipartFile file,Long annuPrizeId){
        //1.权限校验和数据校验
        List<CountScoresImportDto> dtoList = annuPrizeApplyService.checkBatchImportScore(file, annuPrizeId);
        //2.导入成绩
        return annuPrizeApplyService.batchImportScore( dtoList, annuPrizeId)? Response.success("导入成功") : Response.error("导入失败");
    }

    /**
     * 获取课程成绩批量导入的模板(会动态计算学分积和判断是否挂科) (只有正考和计算学分积,才会影响学分积其他都不会影响)
     * @param response
     * @return
     */
    @GetMapping("/getBatchImportScoreTemplate")
    @Log(title = "获取课程成绩批量导入的模板", businessType = BusinessType.OTHER)
    public Response<?> getBatchImportScoreTemplate(HttpServletResponse response){
        return annuPrizeApplyService.getBatchImportScoreTemplate(response)? Response.success("获取成功") : Response.error("获取失败");
    }

    /**
     * 违纪记录批量导入
     * @param file 文件
     * @param annuPrizeId 评奖年度id
     */
    @PostMapping("/batchImportDisciplinary")
    @Log(title = "违纪记录批量导入", businessType = BusinessType.OTHER)
    public Response<?> batchImportDisciplinary(@Valid @RequestPart("file") MultipartFile file, @RequestParam Long annuPrizeId) {
        // 权限校验和数据校验
        List<DisciplinaryImportDto> dtoList = annuPrizeApplyService.checkDisciplinaryImport(file, annuPrizeId);
        // 执行导入
        return annuPrizeApplyService.batchImportDisciplinary(dtoList, annuPrizeId) ?
                Response.success("导入成功") : Response.error("导入失败");
    }

    /**
     * 获取违纪情况批量导入的模板
     * @param response
     */
    @GetMapping("/getImportDisciplinaryTemplate")
    @Log(title = "获取基础分数批量导入的模板", businessType = BusinessType.OTHER)
    public Response<?> getImportDisciplinaryTemplate(HttpServletResponse response){
        return annuPrizeApplyService.getImportDisciplinaryTemplate(response)? Response.success("获取成功") : Response.error("获取失败");
    }

    /**
     * 根据成表的id进行删除成绩(权限老师)
     */
    @DeleteMapping("/deleteScoreById")
    @Log(title = "根据成表的id进行删除成绩", businessType = BusinessType.OTHER)
    public Response<?> deleteScoreById(Long id){
        return annuPrizeApplyService.deleteScoreById(id)? Response.success("删除成功") : Response.error("删除失败");
    }

    /**
     * 根据年度id获取奖学金申请列表(分页),学生使用
     */
    @GetMapping("/getAnnuPrizeApplyList")
    @Log(title = "根据年度id获取成绩列表(分页)", businessType = BusinessType.OTHER)
    public Response<PageDTO<Map<String, Object>>> getAnnuPrizeApplyList(StudentAnnuPrizeApplyDto dto){
        return Response.success(annuPrizeApplyService.getAnnuPrizeApplyList(dto));
    }

    /**
     * 申请表ID进行提交申请
     * @param id 申请表ID
     * @return
     */
    @PutMapping("/submitApply")
    @Log(title = "申请表ID进行提交申请", businessType = BusinessType.OTHER)
    public Response<?> submitApply(Long id){
        return annuPrizeApplyService.submitApply(id)? Response.success("提交成功") : Response.error("提交失败");
    }

    /**
     * 申请修改成绩
     * @param dto
     * @return
     */
    @PutMapping("/requestCorrectionScore")
    @Log(title = "申请修改成绩", businessType = BusinessType.INSERT)
    public Response<?> createAnnuPrize(@Valid @RequestBody RequestCorrectionScoreDto dto) {
        return annuPrizeApplyService.requestCorrectionScore(dto) ? Response.success("申请成功") : Response.error("申请失败");
    }

    /**
     * 教师审批成绩修改
     * @param dto
     * @return
     */
    @PutMapping("/correctionScoreApproval")
    @Log(title = "教师审批成绩修改", businessType = BusinessType.UPDATE)
    public Response<?> teacherApproval(@Valid @RequestBody CorrectionScoreApprovalDto dto) {
        return annuPrizeApplyService.CorrectionScoreApproval(dto) ? Response.success("审批操作完成") : Response.error("审批操作失败");
    }

    /**
     * 导出单个专业节点的年度评奖排行exel
     * @param nodeId 节点id
     * @param yearlyId 年度id
     * @param response
     * @return
     */
    @GetMapping("/exportPrizeRanking")
    public void exportPrizeRanking(@RequestParam Long nodeId, @RequestParam Long yearlyId, HttpServletResponse response) {

        // 构建查询条件
        MajorRanDto dto = new MajorRanDto();
        dto.setNodeId(nodeId);
        dto.setYearlyId(yearlyId);

        // 调用Service层
        collegeClassService.exportPrizeRanking(response,dto);
    }

}
