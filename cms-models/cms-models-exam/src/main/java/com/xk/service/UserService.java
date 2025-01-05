package com.xk.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xk.entity.User;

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

}

