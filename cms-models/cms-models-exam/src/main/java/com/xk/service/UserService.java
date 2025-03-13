package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xk.entity.User;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;


/**
 * 用户信息表(User)表服务接口
 *
 * @author YaWu
 * @since 2024-12-22 14:52:05
 */
public interface UserService extends IService<User> {

    /**
     * 根据用户userName的集合进行校验,判断用户是否存在,如果不存在抛出异常
     */
    void checkUserName(List<String> userNames);



    /**
     * 根据用户信息进行绑定角色
     * @param file 用户信息excel
     * @param rolekey 角色key
     * @return
     */
    boolean importUserBindingRole(MultipartFile file, @NotBlank(message = "角色key不允许为空") String rolekey);

    /**
     * 导入用户信息
     * @param file
     * @return
     */
    boolean importUser(MultipartFile file);

    /**
     * 根据用户信息进行解绑角色
     * @param file
     * @param rolekey
     * @return
     */
    boolean importUserUnbindingRole(MultipartFile file, @NotBlank(message = "角色key不允许为空") String rolekey);

    /**
     * 获取导入模板
     * @param type 0获取绑定和解绑模板,1获取导入用户模板
     * @param response 响应
     * @return
     */
    boolean getExeclTemplate(@NotNull(message = "type不允许为空") @Min(value = 0,message = "type不允许小于0") @Max(value = 1,message = "type不允许大于1") Integer type, HttpServletResponse response);

    /**
     *
     * @param response
     * @return
     */
    boolean getClassExeclTemplate(HttpServletResponse response);
}

