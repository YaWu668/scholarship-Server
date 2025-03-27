package com.xk.control;

import com.cms.common.core.exception.ServiceException;
import com.cms.common.core.web.controller.BaseController;
import com.cms.common.core.web.domain.Response;
import com.cms.common.core.web.page.TableDataInfo;
import com.cms.common.log.annotation.Log;
import com.cms.common.log.enums.BusinessType;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.vo.TreeNodeUserVO;
import com.xk.enums.NodeType;
import com.xk.pojo.TreeNode;
import com.xk.pojo.dto.AnnuPrizeDto;
import com.xk.pojo.dto.MajorRanDto;
import com.xk.pojo.vo.AnnuPrizeVo;
import com.xk.pojo.vo.MajorRankVo;
import com.xk.pojo.vo.YearlyNumberVo;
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
        // 参数校验
        if (!"C".equals(nodeType) && !"G".equals(nodeType)) {
            throw new ServiceException("节点类型参数错误");
        }
        if (nodeId == null || nodeId <= 0) {
            throw new ServiceException("节点id参数错误");
        }
        this.startPage();
        List<TreeNodeUserVO> list = collegeClassService
                .listUsersByNode(nodeId,
                        "C".equals(nodeType)? NodeType.COLLEGE : NodeType.GRADE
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
    public Response<List<TreeNode>> getAwardsNumberNode(){
        return Response.success(collegeClassService.getAwardsNumberNode());
    }

    /**
     * 根据节点id和年度id获取,当前节点设置年度人数<br>
     * 权限(学生除外)
     */
    @GetMapping("/selecyYearlyNumberByNodeIdAndYearlyId")
    @Log(title = "根据节点id和年度id获取,当前节点设置年度人数", businessType = BusinessType.OTHER)
    public Response<YearlyNumberVo> selecyYearlyNumberByNodeIdAndYearlyId(Long nodeId, Long yearlyId){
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

}
