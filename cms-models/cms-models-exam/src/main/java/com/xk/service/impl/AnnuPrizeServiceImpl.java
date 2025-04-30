package com.xk.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cms.common.core.exception.ServiceException;
import com.cms.system.api.domain.pojo.SysUser;
import com.xk.config.ScholarshipConfig;
import com.xk.domain.dto.PageDTO;
import com.xk.entity.*;
import com.xk.enums.NodeType;
import com.xk.mapper.*;
import com.xk.pojo.CreateStudentsApllyInfo;
import com.xk.pojo.dto.AnnuPrizeDto;
import com.xk.pojo.dto.CreateAnnuPrize;
import com.xk.pojo.dto.UpdateAnnuPrize;
import com.xk.pojo.vo.AnnuPrizeVo;
import com.xk.service.AnnuHeadCountService;
import com.xk.service.AnnuPrizeApplyService;
import com.xk.service.AnnuPrizeService;
import com.xk.utils.CalcUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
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
    private final CollegeClassMapper collegeClassMapper;
    /**
     * 年度人数
     */
    private final AnnuHeadCountService annuHeadCountService;
    /**
     * 奖学金配置
     */
    private final ScholarshipConfig sampleConfig;
    /**
     * 用户的mapper
     */
    private final SysUserMapper userMapper;
    /**
     * 申请表mapper
     */
    private final AnnuPrizeApplyService announcementService;
    /**
     * 评奖年度表mapper
     */
    private final AnnuPrizeMapper annuPrizeMapper;
    /**
     * 试卷表mapper
     */
    private final TestPaperMapper testPaperMapper;




    public  AnnuPrize toAnnuPrizeForCreateAnnuPrize(CreateAnnuPrize request) {
        if (request == null) {
            return null;
        }
        AnnuPrize annuPrize = new AnnuPrize();
        annuPrize.setAnnuPrizeName(request.getAnnuPrizeName());
        annuPrize.setStartTime(request.getStartTime());
        annuPrize.setEndTime(request.getEndTime());
        annuPrize.setYearTypeId(request.getYearTypeId());
        String jsonPrettyStr = JSONUtil.toJsonPrettyStr(request.getGradeLevelRequired());
        annuPrize.setGradeLevelRequired(jsonPrettyStr);
        // 获取 年级名称集合
        List<CollegeClass> node = collegeClassMapper.selectList(
                new LambdaQueryWrapper<CollegeClass>()
                        .in(CollegeClass::getCollegeName, request.getGradeLevelRequired())
                        .eq(CollegeClass::getType, NodeType.GRADE.getCode())
        );
        Set<Long> nodeIds = node.stream().map(e -> e.getCollegeClassId()).collect(Collectors.toSet());
        String nodeIdsSrt = JSONUtil.toJsonPrettyStr(nodeIds);
        annuPrize.setNodeId(nodeIdsSrt);

        return annuPrize;
    }
    @Override
    @Transactional
    public boolean createAnnuPrize(CreateAnnuPrize request) {
        //0.创建评奖年,正常参数校验<br>
        List<CollegeClass> yearList = checkCreateAnnuPrize(request);
        AnnuPrize bean = toAnnuPrizeForCreateAnnuPrize(request);
        //1.保存评奖年度表
        boolean save = this.save(bean);
        if (!save) {
            throw new ServiceException("创建评奖年度失败");
        }
        //2.创建年度人数表<br>
        createYearlyToll(bean,yearList);
        //3.创建申请表
        createApplyTable(bean,yearList);
        return true;
    }

    @Override
    public PageDTO<AnnuPrizeVo> getAnnuPrizeList(AnnuPrizeDto dto) {
        //构造条件查询列表
        Page<AnnuPrize> page = dto.toMpPageDefaultSortByCreateTimeDesc();
        LambdaQueryWrapper<AnnuPrize> queryWrapper = new LambdaQueryWrapper<AnnuPrize>()
                .like(StrUtil.isNotBlank(dto.getAnnuPrizeName()), AnnuPrize::getAnnuPrizeName, dto.getAnnuPrizeName());
        this.page(page, queryWrapper);


        //根据学生手册年度id查询
        List<Long> YearTypeIds = new ArrayList<>();

        PageDTO<AnnuPrizeVo> pageDTO = PageDTO.of(page, e -> {
            AnnuPrizeVo vo = toAnnuPrizeVoFroAnnuPrize(e);
            YearTypeIds.add(e.getYearTypeId());
            return vo;
        });
        //查询出来 学生手册 专门map key:学生手册id value:学生手册名称
        Map<Long, String> map = yearTypeMapper.selectList(
                new LambdaQueryWrapper<YearType>()
                        .in(YearType::getYearTypeId, YearTypeIds)
        ).stream().collect(Collectors.toMap(YearType::getYearTypeId, YearType::getYearTypeName));
        //设置学生手册名称
        pageDTO.getList().stream().forEach(e->{
            e.setYearTypeName(map.get(e.getYearTypeId()));
        });

        return pageDTO;
    }

    @Override
    @Transactional
    public boolean updateAnnuPrize(UpdateAnnuPrize request) {
        AnnuPrize annuPrize = this.getById(request.getAnnuPrizeId());
        if (annuPrize == null) {
            throw new ServiceException("评奖年度不存在");
        }
        //校验 开始时间<结束时间
        if (request.getStartTime().after(request.getEndTime())) {
            throw new ServiceException("开始时间不能大于结束时间");
        }
        //设置新的评奖年度信息
        annuPrize.setAnnuPrizeName(request.getAnnuPrizeName());
        annuPrize.setStartTime(request.getStartTime());
        annuPrize.setEndTime(request.getEndTime());
        //根据id进行修改
        return this.updateById(annuPrize);
    }

    @Override
    @Transactional
    public boolean deleteAnnuPrize(Long annuPrizeId) {
        //判断年度是否存在或已被删除
        AnnuPrize annuPrize = this.getById(annuPrizeId);
        if (annuPrize == null) {
            throw new ServiceException("评奖年度不存在或已被删除",400);
        }

        //删除评奖年度(更新对应字段)
        UpdateWrapper<AnnuPrize> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("annu_prize_id", annuPrizeId)
                .set("del_flag", "1");

        return this.update(updateWrapper);
    }

    private static void toAnnuPrizeForUpdateAnnuPrize(UpdateAnnuPrize request, AnnuPrize annuPrize) {
        if (request == null) {
            return ;
        }
        if (annuPrize == null) {
            return ;
        }
        annuPrize.setAnnuPrizeName(request.getAnnuPrizeName());
        annuPrize.setStartTime(request.getStartTime());
        annuPrize.setEndTime(request.getEndTime());
    }

    public static AnnuPrizeVo toAnnuPrizeVoFroAnnuPrize(AnnuPrize e) {
        if (e == null) {
            return null;
        }
        AnnuPrizeVo annuPrizeVo = new AnnuPrizeVo();
        annuPrizeVo.setAnnuPrizeId(e.getAnnuPrizeId());
        annuPrizeVo.setAnnuPrizeName(e.getAnnuPrizeName());
        annuPrizeVo.setStartTime(e.getStartTime());
        annuPrizeVo.setEndTime(e.getEndTime());
        annuPrizeVo.setGradeLevelRequired(e.getGradeLevelRequired());
        annuPrizeVo.setYearTypeId(e.getYearTypeId());
        annuPrizeVo.setCreateBy(e.getCreateBy())
                .setUpdateBy(e.getUpdateBy())
                .setCreateTime(e.getCreateTime())
                .setUpdateTime(e.getUpdateTime());
        return annuPrizeVo;
    }

    private void createApplyTable(AnnuPrize bean, List<CollegeClass> yearList) {
        //1.根据年级id集合获取获取子节点(班级类型)绑定学生id集合( 学生id,班级id,专业id)
        List<CreateStudentsApllyInfo>  apllyInfos= collegeClassMapper.findStudentsByYearList(yearList.stream().map(CollegeClass::getCollegeClassId).collect(Collectors.toList()));

        //2.获取学生4级成绩
        List<SysUser> users = userMapper.selectList(
                new LambdaQueryWrapper<SysUser>()
                        .in(SysUser::getUserId, apllyInfos.stream().map(CreateStudentsApllyInfo::getStudentId).collect(Collectors.toList()))
        );
        //map key:学生id value:4级分数
        Map<Long, String> english = users.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getEnglishLevelFour));

        //3.获取学手册成绩,根据学生手册学年id和学生id进行获取对应学生的成绩
        List<TestPaper> paperList = testPaperMapper.selectList(
                new LambdaQueryWrapper<TestPaper>()
                        .eq(TestPaper::getYearTypeId, bean.getYearTypeId())
                        .in(TestPaper::getUserId, apllyInfos.stream().map(CreateStudentsApllyInfo::getStudentId).collect(Collectors.toList()))
        );

        //学生手册试卷 转为map key为userId value为分数
        Map<Long, String> paperMap = paperList.stream().collect(Collectors.toMap(TestPaper::getUserId, e -> e.getTotalPoints().toString()));

        //写入数据库
        ArrayList<AnnuPrizeApply> arrayList = new ArrayList<>();
        apllyInfos.forEach(e->{
            //基本信息
            AnnuPrizeApply apply = toAnnuPrizeApplyForCreateStudentsApllyInfo(e);
            //评奖年度id
            apply.setAnnuPrizeId(bean.getAnnuPrizeId());
            //4级
            apply.setEnglishLevelFour(english.get(e.getStudentId()));
            apply.setTotalPoints(paperMap.get(e.getStudentId()));
            arrayList.add(apply);
        });

        boolean saveBatch = announcementService.saveBatch(arrayList);
        if (!saveBatch) {
            throw new ServiceException("创建评奖年度失败");
        }

    }

    public static AnnuPrizeApply toAnnuPrizeApplyForCreateStudentsApllyInfo(CreateStudentsApllyInfo e) {
        if (e == null) {
            return null;
        }
        AnnuPrizeApply annuPrizeApply = new AnnuPrizeApply();
        annuPrizeApply.setStudnetUserId(e.getStudentId());
        annuPrizeApply.setCollegeClassId(e.getClassId());
        annuPrizeApply.setMajorId(e.getMajorId());
        return annuPrizeApply;
    }

    /**
     * 创建年度人数表,错误就抛出异常
     * @param bean 新创建的评奖年度
     * @param yearList 哪些年级可以进行创建
     */
    private void createYearlyToll(AnnuPrize bean,List<CollegeClass> yearList) {
        //1.把年级转子节点(专业)
        List<CollegeClass> major = yearlyToMajor(yearList);
        //2.把年级转为父节点(学院)
        List<CollegeClass> collegeList = yearlyToCollege(yearList);
        //3.写专业
        boolean isMajorSuccess= majorYearlyNumber(bean,major);
        if (!isMajorSuccess) {
            throw new ServiceException("创建年度人数表失败");
        }
        //4.写学院
        // 根据 parentId 进行分组 key:父节点(学院id) value:子节点(年级集合)
        Map<Long, List<CollegeClass>> groupedByParentId = yearList.stream()
                .collect(Collectors.groupingBy(CollegeClass::getParentId));
        boolean  isCollegeSuccess= collegeYearlyNumber(bean,collegeList,groupedByParentId);
        if (!isCollegeSuccess) {
            throw new ServiceException("创建年度人数表失败");
        }
    }

    /**
     * 根据学院集合来创建年度人数表
     * @param bean 新创建的评奖年度
     * @param collegeList 学院集合
     * @param groupedByParentId 年级的map集合 key:父节点(学院id) value:子节点(年级集合)
     * @return 创建成功返回true,否则返回false
     */
    private boolean collegeYearlyNumber(AnnuPrize bean, List<CollegeClass> collegeList, Map<Long, List<CollegeClass>> groupedByParentId) {
        //1.准备插入数据集合
        List<AnnuHeadCount> newDateList = new ArrayList<>();

        for (CollegeClass node : collegeList) {
            //给当前学院准备年度人数表数据
            AnnuHeadCount data = new AnnuHeadCount();

            //获取当前学校,选择年级有多少人数
            String  count = getCollegeNumber(node, groupedByParentId);
            //学院总人数 * 20% = (只舍不入) 学院总人数
            String countWinningTotal = CalcUtil.evalTruncate(count+"*"+sampleConfig.getCollegeTotal()).toString();
            data
                    .setCountType(node.getType())
                    .setCollegeClassId(node.getCollegeClassId())
                    .setAnnuPrizeId(bean.getAnnuPrizeId())
                    .setTotal(count)
                    .setCountWinningTotal(countWinningTotal);
            newDateList.add(data);
        }
        if(CollUtil.isEmpty(newDateList)){
            throw new ServiceException("没有数据无法创建年度人数表");
        }
        return annuHeadCountService.saveBatch(newDateList);
    }

    /**
     * 根据学校id获取当前有多少人数(用户已经指导那个年级)
     * @param node 学院节点
     * @param map map集合 key:父节点(学院id) value:子节点(年级集合,这个是用户年级)
     * @return 当前学院有多少人(用户指导年级范围的)
     */
    private String getCollegeNumber(CollegeClass node, Map<Long, List<CollegeClass>> map) {
        if(!map.containsKey(node.getCollegeClassId())){
            throw new ServiceException("获取学院人数失败");
        }
        List<CollegeClass> list = map.get(node.getCollegeClassId());
        if (CollUtil.isEmpty(list)) {
            return "0";
        }
        long count = 0;

        for (CollegeClass e : list) {
            //当前学院的年级节点
            Long i = collegeClassMapper.getStudentCountByNodeId(e.getCollegeClassId());
            count += i;
        }
        return String.valueOf(count);
    }


    /**
     * 根据专业集合来创建年度人数表
     * @param bean 新创建的评奖年度
     * @param major 专业集合
     * @return
     */
    private boolean majorYearlyNumber(AnnuPrize bean, List<CollegeClass> major) {
        //1.准备插入数据集合
        List<AnnuHeadCount> newDateList = new ArrayList<>(); //专业类型的年度人数表数据


        for (CollegeClass node : major) {
            //给当前专业准备年度人数表数据
            AnnuHeadCount data = new AnnuHeadCount();
            //获取当前专业有多少人
            String  count = collegeClassMapper.getStudentCountByNodeId(node.getCollegeClassId()).toString();//总人数
            //总人数*20%(同年级同专业限制) = 获奖名额
            String total = CalcUtil.evalRound(count + "*" + sampleConfig.getTotal()).toString();
            //特等 获奖名额*2% = 特等奖名额
            String grandPrize = CalcUtil.evalRound(total + "*" + sampleConfig.getTopGrade()).toString();
            //一等奖 获奖名额*6% = 一等奖名额
            String firstPrize = CalcUtil.evalRound(total+"*"+ sampleConfig.getFirstPrize()).toString();
            //二等奖 获奖名额*15% = 二等奖名额
            String secondPrize= CalcUtil.evalRound(total+"*"+ sampleConfig.getAccessit()).toString();

            data
                    .setCountType(node.getType())
                    .setCollegeClassId(node.getCollegeClassId())
                    .setAnnuPrizeId(bean.getAnnuPrizeId())
                    .setTotal(count)
                    .setWinningTotal(total)
                    .setCountWinningTotal(total)
                    //特等奖 获奖名额*2% = 特等奖名额
                    .setGrandPrize(grandPrize)
                    //一等奖 获奖名额*6% = 一等奖名额
                    .setFirstPrize(firstPrize)
                    //二等奖 获奖名额*15% = 二等奖名额
                    .setSecondPrize(secondPrize)
                    //三等奖 (获奖名额-(特等奖名额+一等奖名额+二等奖名额)) = 三等奖名额
                    .setThirdPrize(CalcUtil.evalRound(total+"-"+grandPrize+"-"+firstPrize+"-"+secondPrize).toString());
            newDateList.add(data);
        }
        return  annuHeadCountService.saveBatch(newDateList);
    }

    /**
     * 传入年级集合,返回年级集合的父节点
     * @param yearList 年级集合
     * @return 年级集合对应的父节点集合
     */
    private List<CollegeClass> yearlyToCollege(List<CollegeClass> yearList) {
        if (yearList.isEmpty()) {
            return Collections.emptyList();
        }
        List<CollegeClass> collegeList = collegeClassMapper.selectList(
                new LambdaQueryWrapper<CollegeClass>()
                        .in(CollegeClass::getCollegeClassId, yearList.stream().map(CollegeClass::getParentId).collect(Collectors.toList()))
                        .eq(CollegeClass::getType, NodeType.COLLEGE.getCode())
        );
        if (CollUtil.isEmpty(collegeList)) {
            throw new ServiceException("获取学院失败");
        }
        return collegeList;
    }

    /**
     * 传入年级年级集合,返回年级集合的子节点
     * @param yearList 年级集合
     * @return 年级集合对应的子节点集合
     */
    private List<CollegeClass> yearlyToMajor(List<CollegeClass> yearList) {
        if (yearList.isEmpty()) {
            return Collections.emptyList();
        }
        List<CollegeClass> major = collegeClassMapper.selectList(
                new LambdaQueryWrapper<CollegeClass>()
                        .in(CollegeClass::getParentId,
                                yearList.stream()
                                        .map(CollegeClass::getCollegeClassId)//当前节点的id就专业的父节点
                                        .collect(Collectors.toList()))
                        .eq(CollegeClass::getType, NodeType.MAJOR.getCode())
        );
        if (CollUtil.isEmpty(major)) {
            throw new ServiceException("获取专业失败");
        }
        return major;
    }

    /**
     * 创建评奖年度校验
     * @param request 请求参数
     * @return 请求创建评奖年度,有哪些年级可以进行评奖,会存在多个同名的年级集合(这个返回值就为减少查询数据库)
     */
    private List<CollegeClass> checkCreateAnnuPrize(CreateAnnuPrize request) {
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
        List<CollegeClass> gradeList = collegeClassMapper.selectList(
                new LambdaQueryWrapper<CollegeClass>()
                        .in(CollegeClass::getCollegeName, request.getGradeLevelRequired())
                        .eq(CollegeClass::getType, NodeType.GRADE.getCode())
        );
        //转为map key:节点名称 value:节点对象
        Set<String> nameSet = gradeList.stream().map(CollegeClass::getCollegeName).collect(Collectors.toSet());
        request.getGradeLevelRequired().forEach(e->{
            if (!nameSet.contains(e)) {
                throw new ServiceException("选择年级不存在");
            }
        });
        return gradeList;
    }
}

