package com.xk.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cms.common.core.exception.ServiceException;
import com.xk.entity.User;
import com.xk.mapper.UserMapper;
import com.xk.service.UserService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户信息表(User)表服务实现类
 *
 * @author YaWu
 * @since 2024-12-22 14:52:05
 */
@Service("userService")
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Override
    public void checkUserName(List<String> userNames) {
        if (userNames == null || userNames.isEmpty()) {
            throw new ServiceException("用户账号不能为空",400);
        }
        // 从数据库查询所有存在的 userName
        List<User> users = this.lambdaQuery()
                .in(User::getUserName, userNames)
                .select(User::getUserName)
                .list();
        // 提取存在的 userName
        Set<String> existingUserNames = users.stream()
                .map(User::getUserName)
                .collect(Collectors.toSet());
        // 找到不存在的 userName
        List<String> missingUserNames = userNames.stream()
                .filter(userName -> !existingUserNames.contains(userName))
                .collect(Collectors.toList());
        // 如果有不存在的 userName，则抛出异常
        if (!missingUserNames.isEmpty()) {
            throw new ServiceException("以下用户账号不存在: " + String.join(", ", missingUserNames),400);
        }

    }
}

