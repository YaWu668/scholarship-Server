package com.xk.control;

import com.cms.common.core.exception.ServiceException;
import com.cms.common.core.web.controller.BaseController;
import com.cms.common.core.web.domain.Response;
import com.cms.common.core.web.page.TableDataInfo;
import com.xk.domain.vo.TreeNodeUserVO;
import com.xk.enums.NodeType;
import com.xk.pojo.vo.TreeNode;
import com.xk.service.CollegeClassService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import javax.validation.constraints.Pattern;
import java.util.List;

/**
 * 学校操作控制器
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
     * 获取学校树形结构,老师,管理员,学院可以使用
     */
    @GetMapping("/treeList")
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

    /**
     * 学院结果人员绑定 (学生之外的角色)
     * @param file 文件
     * @param type 学院(college)/老师(teacher)/学生(student)
     * @return
     */
    @PostMapping("/batchBinding")
    public Response<?> batchBinding(@Valid @RequestPart("file") MultipartFile file, @Pattern(regexp = "[college|teacher|student]", message = "类型参数错误") String type){
        return collegeClassService.batchBinding(file, type) ? Response.success("导入成功") : Response.error("导入失败");
    }

}
