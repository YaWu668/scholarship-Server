package com.xk.control;

import com.cms.common.core.web.domain.Response;
import com.cms.common.log.annotation.Log;
import com.cms.common.log.enums.BusinessType;
import com.xk.pojo.vo.dto.NodeCreateRequest;
import com.xk.service.CollegeClassService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequiredArgsConstructor
@RequestMapping("/scholarship/admin")
public class AdminController {
    /**
     * 学院结构服务
     */
    private final CollegeClassService collegeClassService;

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
}
