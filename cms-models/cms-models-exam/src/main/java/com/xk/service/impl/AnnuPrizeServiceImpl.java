package com.xk.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cms.common.core.exception.ServiceException;
import com.xk.entity.AnnuPrize;
import com.xk.entity.CollegeClass;
import com.xk.entity.YearType;
import com.xk.enums.NodeType;
import com.xk.mapper.AnnuPrizeMapper;
import com.xk.mapper.CollegeClassMapper;
import com.xk.mapper.YearTypeMapper;
import com.xk.pojo.vo.dto.CreateAnnuPrize;
import com.xk.service.AnnuPrizeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 评奖年度表(AnnuPrize)表服务实现类
 *
 * @author yawu
 * @since 2025-03-15 13:34:39
 */
@RequiredArgsConstructor
@Service("annuPrizeService")
public class AnnuPrizeServiceImpl extends ServiceImpl<AnnuPrizeMapper, AnnuPrize> implements AnnuPrizeService {
    /**
     * 学生手册年度Mapper
     */
    private final YearTypeMapper yearTypeMapper;
    /**
     * 学校结构的,mapper
     */
    private final CollegeClassMapper CollegeClassMapper;
    @Override
    public boolean createAnnuPrize(CreateAnnuPrize request) {
        //0.创建评奖年,正常参数校验<br>
        checkCreateAnnuPrize(request);
        //1.创建年度人数表<br>

        //2.创建年度人数表,根据选择年级进行创建,从专业进行一级到学院<br>

        //3.创建申请表
        return false;
    }

    /**
     * 创建评奖年度校验
     * @param request
     */
    private void checkCreateAnnuPrize(CreateAnnuPrize request) {
        //开始时间<结束时间
        if (request.getStartTime().after(request.getEndTime())) {
            throw new ServiceException("开始时间不能大于结束时间");
        }
        //1.校验学生手册是否存在
        YearType yearType = yearTypeMapper.selectById(request.getYearTypeId());
        if (yearType == null) {
            throw new ServiceException("选择学生手册年度不存在");
        }
        //查询年级list
        List<CollegeClass> gradeList = CollegeClassMapper.selectList(
                new LambdaQueryWrapper<CollegeClass>()
                        .in(CollegeClass::getCollegeName, request.getGradeLevelRequired())
                        .eq(CollegeClass::getType, NodeType.GRADE.getCode())
        );
        //转为map key:节点名称 value:节点对象
        Map<String, CollegeClass> nameMap = gradeList.stream().collect(Collectors.toMap(CollegeClass::getCollegeName, e -> e));
        request.getGradeLevelRequired().forEach(e->{
            if (!nameMap.containsKey(e)) {
                throw new ServiceException("选择年级不存在");
            }
        });
    }
}

