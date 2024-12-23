package com.xk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xk.entity.User;
import org.apache.ibatis.annotations.Mapper;


/**
 * 用户信息表(User)表数据库访问层
 *
 * @author YaWu
 * @since 2024-12-22 14:52:05
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

}

