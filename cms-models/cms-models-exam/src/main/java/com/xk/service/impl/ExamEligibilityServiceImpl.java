package com.xk.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cms.common.core.exception.ServiceException;
import com.cms.common.core.web.domain.Response;
import com.xk.domain.dto.AddExamEligibilityDto;
import com.xk.domain.dto.ExamEligibilityDto;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.vo.ExamEligibilityVo;
import com.xk.entity.ExamEligibility;
import com.xk.entity.User;
import com.xk.entity.YearType;
import com.xk.mapper.ExamEligibilityMapper;
import com.xk.service.ExamEligibilityService;
import com.xk.service.UserService;
import com.xk.service.YearTypeService;
import com.xk.utils.BeanCopyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 考试资格表(ExamEligibility)表服务实现类
 *
 * @author YaWu
 * @since 2024-12-14 23:59:12
 */
@Service("examEligibilityService")
@RequiredArgsConstructor
public class ExamEligibilityServiceImpl extends ServiceImpl<ExamEligibilityMapper, ExamEligibility> implements ExamEligibilityService {
    /**
     * 年度类型服务
      */
    private final YearTypeService yearTypeService;
    /**
     * 用户服务
     */
    private final UserService userService;
    @Override
    public PageDTO<ExamEligibilityVo> getExamEligibilityList(ExamEligibilityDto examEligibilityDto) {
        //1.条件构造
        LambdaQueryWrapper<ExamEligibility> queryWrapper = new LambdaQueryWrapper<ExamEligibility>()
                .like(StrUtil.isNotBlank(examEligibilityDto.getUserName()), ExamEligibility::getUserName, examEligibilityDto.getUserName())
                .like(StrUtil.isNotBlank(examEligibilityDto.getNickName()), ExamEligibility::getNickName, examEligibilityDto.getNickName())
                .like(StrUtil.isNotBlank(examEligibilityDto.getYearTypeName()), ExamEligibility::getYearTypeName, examEligibilityDto.getYearTypeName());
        //2.分页查询
        Page<ExamEligibility> page = examEligibilityDto.toMpPageDefaultSortByCreateTimeDesc();
        //3.返回结果
        this.page(page, queryWrapper);
        return PageDTO.of(page,ExamEligibilityVo.class);
    }

    @Override
    public Response addExamEligibility(AddExamEligibilityDto addExamEligibilityDto) {
        //用户信息转为list
        ArrayList<String> list = new ArrayList<>();
        list.add(addExamEligibilityDto.getUserName());
        //2.写入数据库
        boolean b = this.addExamEligibility(addExamEligibilityDto.getYearTypeId(), list);
        if (b) {
            return Response.success();
        }
        return Response.error("添加失败");
    }

    @Override
    public boolean addExamEligibility(Long yearTypeId, List<String> userNames) {
        if (userNames == null || userNames.isEmpty()) {
            throw new ServiceException("用户账号不能为空",400);
        }
        Set<String> UserNameSet = userNames.stream()
                .collect(Collectors.toSet());
        //1.校验年度id
        if (yearTypeId == null) {
            throw new ServiceException("年度id不可以为null", 400);
        }
        List<YearType> list = yearTypeService.lambdaQuery()
                .eq(YearType::getYearTypeId, yearTypeId)
                .list();
        if (list == null || list.size() <= 0) {
            throw new ServiceException("年度不存在");
        }
        //2.校验学号是否存在
        userService.checkUserName(userNames);
        //3.获取年度信息
        YearType yearType = list.get(0);
        //4.获取用户信息list
        List<User> users = userService.lambdaQuery()
                .in(User::getUserName, userNames)
                .list();
        List<User> doesNotExistUserName = users.stream()
                .filter(user -> !UserNameSet.contains(user.getUserName()))
                .collect(Collectors.toList());
        if (!doesNotExistUserName.isEmpty()){
            throw new ServiceException("以下用户账号不存在: " + doesNotExistUserName.stream().map(User::getUserName).collect(Collectors.joining(", ")),400);
        }
        //5.把用户信息和年度信息转为考试资格信息
        List<ExamEligibility> eligibilities = BeanCopyUtils.copyBeans(users, ExamEligibility.class);
        eligibilities.stream()
                .forEach(e->{
                    e.setYearTypeId(yearType.getYearTypeId());
                    e.setYearTypeName(yearType.getYearTypeName());
                });
        //6.判断用户id和年度id是否重复
        List<ExamEligibility> repeatList= this.lambdaQuery()
                .in(ExamEligibility::getUserId, users.stream().map(User::getUserId).collect(Collectors.toList()))
                .eq(ExamEligibility::getYearTypeId, yearTypeId)
                .list();
        if (repeatList.size() > 0) {
            StringBuffer sb = new StringBuffer();
            repeatList.forEach(e->{
                // 账号:xxx 和 用户名:xxx
                sb.append("账号:").append(e.getUserName()).append(" 和 用户名:").append(e.getNickName()).append(" \n");
            });
            throw new ServiceException("该年度下已存在该用户\n"+sb, 400);
        }

        //6.写入数据库
        boolean b = this.saveBatch(eligibilities);
        if (b) {
            return true;
        }
        return false;
    }
}

