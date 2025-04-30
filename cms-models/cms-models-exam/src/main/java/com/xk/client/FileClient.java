package com.xk.client;

import com.cms.common.core.web.domain.Response;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/*
 * file模块微服务调用接口
*/
@FeignClient(name = "cms-file",  contextId = "fileClient")
public interface FileClient {
    /**
     * 判断文件是否存在
     * @param fileName 文件名
     * @return
     */
    @GetMapping("/fileIsNull")
    Response fileIsNull(@RequestParam("fileName") String fileName);
}
