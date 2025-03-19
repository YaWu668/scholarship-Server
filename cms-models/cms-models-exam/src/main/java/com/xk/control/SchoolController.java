package com.xk.control;

import com.cms.common.core.web.controller.BaseController;
import com.cms.common.core.web.domain.Response;
import com.cms.common.core.web.page.TableDataInfo;
import com.xk.domain.vo.TreeNodeUserVO;
import com.xk.pojo.vo.TreeNode;
import com.xk.service.CollegeClassService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

}
