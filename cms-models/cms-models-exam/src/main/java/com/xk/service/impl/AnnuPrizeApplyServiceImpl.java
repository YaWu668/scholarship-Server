package com.xk.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cms.common.core.exception.ServiceException;
import com.cms.common.core.utils.ExcelUtils;
import com.cms.common.core.web.domain.Response;
import com.cms.common.security.utils.SecurityUtils;
import com.cms.system.api.domain.pojo.SysUser;
import com.xk.client.FileClient;
import com.xk.config.ExamNacosConfig;
import com.xk.config.ScholarshipConfig;
import com.xk.domain.dto.CorrectionScoreApprovalDto;
import com.xk.domain.dto.DisciplinaryImportDto;
import com.xk.domain.dto.PageDTO;
import com.xk.domain.dto.RequestCorrectionScoreDto;
import com.xk.entity.*;
import com.xk.enums.*;
import com.xk.mapper.AnnuPrizeApplyMapper;
import com.xk.mapper.ScoresMapper;
import com.xk.pojo.MaterialDTO;
import com.xk.pojo.RemarkDTO;
import com.xk.pojo.dto.*;
import com.xk.service.*;
import com.xk.utils.GpaCalcUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 奖学金申请表(AnnuPrizeApply)表服务实现类
 *
 * @author yawu
 * @since 2025-03-15 13:35:48
 */
@RequiredArgsConstructor
@Service("annuPrizeApplyService")

public class AnnuPrizeApplyServiceImpl extends ServiceImpl<AnnuPrizeApplyMapper, AnnuPrizeApply> implements AnnuPrizeApplyService {
    /**
     * 用户表服务类
     */
    private final SysUserService sysUserService;
    /**
     * 申请表
     */
    private final AnnuPrizeApplyMapper baseMapper;
    /**
     * 成绩服务类
     */
    private final ScoresService scoresService;
    /**
     * 评奖年度服务
     */
    @Lazy
    @Autowired
    private  AnnuPrizeService annuPrizeService;
    /**
     * 学院班级服务类
     */
    @Lazy
    @Autowired
    private  CollegeClassService collegeClassService;
    /**
     * 年度人数表服务
     */
    @Lazy
    @Autowired
    private AnnuHeadCountService annuHeadCountService;
    /**
     * 奖学金配置
     */
    private final ScholarshipConfig scholarshipConfig;
    /**
     * 学生手册配置类
     */
    private final ExamNacosConfig examNacosConfig;
    /**
     * 成绩表
     */
    private final ScoresMapper scoresMapper;

    /*
     * 文件微服务调用
     * */
    private final FileClient fileClient;

    @Override
    public boolean batchAudit(BatchAuditDto dto) {
        //1.校验申请表全部都存在,申请表都是相同年度,并且相同學院
        List<AnnuPrizeApply> applyList = checkExistAndTheStatusIsConsistent(dto);
        //2.获取当前状态
        String status = applyList.get(0).getStatus();
        ApplyStatus applyStatus = ApplyStatus.fromCode(status);
        //3.获取年度
        Long annuPrizeId = applyList.get(0).getAnnuPrizeId();
        AnnuPrize annuPrize = annuPrizeService.getById(annuPrizeId);
        if(annuPrize == null){
            throw new ServiceException("当前评奖年度不存在或已过期,数据不正常请联系管理员");
        }else if(!annuPrize.isCurrentTimeWithinRange()){
            throw new ServiceException("当前时间不在评奖年度时间范围内,设置的实际时间:"+annuPrize.getFormattedTimeRange());
        }
        //4.获取年度人数表
        //4.1获取专业节点 和 学院节点
        CollegeClass parentNode = collegeClassService.getTopLevelCollege(applyList.get(0).getCollegeClassId());
//        CollegeClass majorNode = collegeClassService.getById(applyList.get(0).getMajorId());
        //年度一样,学院一样,但是专业节点id不一样
        List<CollegeClass> majorNodeList = collegeClassService.lambdaQuery()
                .in(CollegeClass::getCollegeClassId, applyList.stream().map(AnnuPrizeApply::getMajorId)
                .distinct()
                .collect(Collectors.toList()))
                .list();

        //转为Map key:专业id value:专业节点
        Map<Long, CollegeClass> majorNodeMap = majorNodeList.stream()
                .collect(Collectors.toMap(CollegeClass::getCollegeClassId, v -> v));


        if(parentNode == null || majorNodeList == null || CollUtil.isEmpty(majorNodeList)){
            throw new ServiceException("当前申请数据有误,请联系管理员");
        }else if( NodeType.COLLEGE != NodeType.fromCode(parentNode.getType()) ||
                majorNodeList.stream().anyMatch(node -> NodeType.MAJOR != NodeType.fromCode(node.getType()))  ) {
            throw new ServiceException("当前申请数据有误,请联系管理员,节点类型有错误");
        }

        //4.2获取年度人数表
        //学院的年度人数表
         List<AnnuHeadCount> collegeNodeHeadCountList = annuHeadCountService.lambdaQuery() // 学院的年度人数
                .eq(AnnuHeadCount::getCountType, NodeType.COLLEGE.getCode())  //学院节点类型
                .eq(AnnuHeadCount::getCollegeClassId, parentNode.getCollegeClassId()) //学院节点id
                .eq(AnnuHeadCount::getAnnuPrizeId, annuPrizeId) //年度id
                .list();
        if(CollUtil.isEmpty(collegeNodeHeadCountList) || collegeNodeHeadCountList.size() != 1){
            throw new ServiceException(CollUtil.isEmpty(collegeNodeHeadCountList)?
                    "当前申请数据有误,请联系管理员,学院:"+parentNode.getCollegeName()+" ,没有该年度的年度人数表":
                    "当前申请数据有误,请联系管理员,学院:"+parentNode.getCollegeName()+"改年度数量超出,实际数量为:"+collegeNodeHeadCountList.size());
        }
        AnnuHeadCount parentNodeHeadCount = collegeNodeHeadCountList.get(0);
        //专业集合的年度人数表
        List<AnnuHeadCount> majorNodeHeadCountList  = annuHeadCountService.lambdaQuery() // 专业的年度人数
                .eq(AnnuHeadCount::getCountType, NodeType.MAJOR.getCode())  //专业节点类型
                .in(AnnuHeadCount::getCollegeClassId, majorNodeList.stream()
                        .map(CollegeClass::getCollegeClassId)
                        .distinct()
                        .collect(Collectors.toList())) //专业节点id集合
                .eq(AnnuHeadCount::getAnnuPrizeId, annuPrizeId) //年度id
                .list();
        //统计申请表有多少个专业数量
        long count = applyList.stream().map(AnnuPrizeApply::getMajorId).distinct().count();
        if(CollUtil.isEmpty(majorNodeHeadCountList) || majorNodeHeadCountList.size() != count){
            throw new ServiceException(CollUtil.isEmpty(majorNodeHeadCountList)?
                    "当前申请表据有误,请联系管理员,专业数量为:"+count+" ,没有该年度的年度人数表":
                    "当前申请表据有误,请联系管理员,专业数量为:"+count+" 专业数量和专业年度人数表数量不一致,实际数量为:"+majorNodeHeadCountList.size());
        }
        //转为 mp: key:专业id value:专业的年度人数表
        Map<Long, AnnuHeadCount> majorNodeHeadCountMap = majorNodeHeadCountList.stream()
                                                            .collect(Collectors.toMap(AnnuHeadCount::getCollegeClassId, v -> v));


        //5.申请表进行根据专业分组 ,map key:专业id value:专业下的申请表集合
        Map<Long, List<AnnuPrizeApply>> applyMap = applyList.stream().collect(Collectors.groupingBy(AnnuPrizeApply::getMajorId));


        //1.状态流程
        if (applyStatus == ApplyStatus.APPLIED){ //权限:绑定老师,人数判断 状态2
            updateApplied(dto, applyMap, majorNodeHeadCountMap, majorNodeMap, parentNodeHeadCount, parentNode,applyList);
        }else if( applyStatus == ApplyStatus.APPROVED){ //权限:绑定学院,人数判断 状态3
            updateApproved(dto, applyList, applyMap, majorNodeHeadCountMap, majorNodeMap, parentNodeHeadCount, parentNode);
        }else if( applyStatus == ApplyStatus.COLLEGE_REVIEW){//权限:管理员,人数判断 状态4
            updateCollegeReview(dto, applyMap, majorNodeHeadCountMap, majorNodeMap, parentNodeHeadCount, parentNode);
        }else if(applyStatus == ApplyStatus.SCHOOL){// 权限:绑定学院 状态-2
            updateSchool(dto, applyList, applyMap);
        }else if(applyStatus == ApplyStatus.COLLEGE_REJECTED){//权限:绑定辅导员,人数判断 状态-1
            updateApplied(dto, applyMap, majorNodeHeadCountMap, majorNodeMap, parentNodeHeadCount, parentNode,applyList);
        }else if(applyStatus == ApplyStatus.REJECTED){//权限:辅导员 状态0
            updateRejected(dto, applyList, applyMap);
        }else {
            throw new ServiceException("当中其他不能进行继续操作,当前状态是:"+ applyStatus.getDescription());
        }
        return true;
    }

    /**
     * 状态 切换 状态0 -> 状态1
     * @param dto 请求参
     * @param applyList 申请表集合
     * @param applyMap 申请表map key:专业id value:专业下的申请表集合
     */
    private void updateRejected(BatchAuditDto dto, List<AnnuPrizeApply> applyList, Map<Long, List<AnnuPrizeApply>> applyMap) {
        //1.权限校验,批量操作节点,当前用户是否有老师的权限
        checkTeacherNodePermissions(applyList);

        //2.遍历申请表map集合,需要一个一个专业的来操作
        applyMap.forEach((majorId, list) -> { // 辅导员进行转换为待申请状态
            //3.批量更新申请表状态
            list.forEach(e->{
                //1.更新状态
                e.setStatus(ApplyStatus.NOT_APPLIED.getCode());
            });
            if(!this.updateBatchById(list)){
                throw new ServiceException("更新申请表状态失败");
            }
        });
    }

    /**
     * 学校审核 状态-2 到 状态-1 (只有一个推荐)
     * @param dto 请求参数
     * @param applyList  申请表集合
     * @param applyMap 表集合map key:专业id value:专业下的申请表集合
     */
    private void updateSchool(BatchAuditDto dto, List<AnnuPrizeApply> applyList, Map<Long, List<AnnuPrizeApply>> applyMap) {
        //1.校验权限,批量操作节点,当前用户是否有学院的权限
        checkCollegeNodePermissions(applyList);
        //2.遍历申请表map集合,需要一个一个专业的来操作
        applyMap.forEach((majorId, list) -> { //学院推荐给辅导员,不需要人数校验
            //1.校验备注
            dto.checkRemark();
            //3.批量更新申请表状态
            list.forEach(e->{
                //1.更新状态
                e.setStatus(ApplyStatus.COLLEGE_REJECTED.getCode());
                //2.更新拒绝备注
                RemarkDTO remarkDTO = e.getRemarkDTO();
                remarkDTO.setCollege(dto.getRemarks());
                e.setRemarkDTO(remarkDTO);
            });
            if(!this.updateBatchById(list)){
                throw new ServiceException("更新申请表状态失败");
            }
        });
    }

    /**
     * 批量审核 状态4 -> 状态5 或者 状态4 -> 状态-2
     * @param dto 请求参数
     * @param applyMap map key:专业id value:专业下的申请表集合
     * @param majorNodeHeadCountMap map key:专业id value:专业下的年度人数表
     * @param majorNodeMap key:专业id value:专业节点
     * @param parentNodeHeadCount 学院节点的年度人数表
     * @param parentNode 学院节点
     */
    private void updateCollegeReview(BatchAuditDto dto, Map<Long, List<AnnuPrizeApply>> applyMap, Map<Long, AnnuHeadCount> majorNodeHeadCountMap, Map<Long, CollegeClass> majorNodeMap, AnnuHeadCount parentNodeHeadCount, CollegeClass parentNode) {
        //1.校验权限当前操作需要管理员才可以
        if(!collegeClassService.hasRole(SysRoleEnum.ADMIN, SysRoleEnum.QU_ADMIN)){
            throw new ServiceException("当前操作需要管理员(校级)权限");
        }

        //2.遍历申请表map集合,需要一个一个专业的来操作
        applyMap.forEach((majorId, list) -> {
            // 获取专业节点的年度人数表
            AnnuHeadCount majorNodeHeadCount = majorNodeHeadCountMap.get(majorId);

            //2.1.进行通过操作需要判断人数, PS:进行到这里他们已经占用名额了,这里校验只是为了防止名额超出,只要超出,所有同意路径全部不可以操作
            if(dto.getStatus()) {
                //2.1.1  专业和学院名额 是否超出
                checkMajorAndCollegeQuota(majorNodeMap, parentNodeHeadCount, parentNode, majorId, majorNodeHeadCount);

                //3.判断是否符合条件
                checkApplyQualified(list);

                //PS:这里不需要修改年度人数表,因为已经占用名额了,这里只需要修改申请表状态即可

                //4.批量更新申请表状态
                list.forEach(e->e.setStatus(ApplyStatus.APPLICATION_SUCCESS.getCode()));
                if(!this.updateBatchById(list)){
                    throw new ServiceException("更新申请表状态失败");
                }
            }else {//拒绝需要修改年度人数表
                //1.更新专业和学院名额 进行减少更新,状态4 到 状态-2 所有需要减少名额
                updateAnnuHeadCountReducemQuota(majorNodeMap, parentNodeHeadCount, parentNode, majorId, list, majorNodeHeadCount);
                //校验备注
                dto.checkRemark();
                //2.批量更新申请表状态
                list.forEach(e->{
                    //1.更新状态
                    e.setStatus(ApplyStatus.SCHOOL.getCode());
                    //2.更新拒绝备注
                    RemarkDTO remarkDTO =  e.getRemarkDTO();
                    remarkDTO.setAdmin(dto.getRemarks());
                    e.setRemarkDTO(remarkDTO);
                });
                if(!this.updateBatchById(list)){
                    throw new ServiceException("更新申请表状态失败");
                }
            }

        });
    }

    /**
     * 批量审核 状态3 -> 状态4 或者 状态3 -> 状态-1
     * @param dto 请求参数
     * @param applyList 申请表集合
     * @param applyMap map key:专业id value:专业下的申请表集合
     * @param majorNodeHeadCountMap map key:专业id value:专业下的年度人数表
     * @param majorNodeMap key:专业id value:专业节点
     * @param parentNodeHeadCount 学院节点的年度人数表
     * @param parentNode 学院节点
     */
    private void updateApproved(BatchAuditDto dto, List<AnnuPrizeApply> applyList, Map<Long, List<AnnuPrizeApply>> applyMap, Map<Long, AnnuHeadCount> majorNodeHeadCountMap, Map<Long, CollegeClass> majorNodeMap, AnnuHeadCount parentNodeHeadCount, CollegeClass parentNode) {
        //1.校验权限,批量操作节点,当前用户是否有学院的权限
        checkCollegeNodePermissions(applyList);

        //2.遍历申请表map集合,需要一个一个专业的来操作
        applyMap.forEach((majorId, list) -> {
            // 获取专业节点的年度人数表
            AnnuHeadCount majorNodeHeadCount = majorNodeHeadCountMap.get(majorId);

            //2.1.进行通过操作需要判断人数, PS:进行到这里他们已经占用名额了,这里校验只是为了防止名额超出,只要超出,所有同意路径全部不可以操作
            if(dto.getStatus()) {
                //1.校验 专业和学院名额 是否超出
                checkMajorAndCollegeQuota(majorNodeMap, parentNodeHeadCount, parentNode, majorId, majorNodeHeadCount);

                //3.判断是否符合条件
                checkApplyQualified(list);

                //PS:这里不需要修改年度人数表,因为已经占用名额了,这里只需要修改申请表状态即可

                //4.批量更新申请表状态
                list.forEach(e->e.setStatus(ApplyStatus.COLLEGE_REVIEW.getCode()));
                if(!this.updateBatchById(list)){
                    throw new ServiceException("更新申请表状态失败");
                }
            }else {//拒绝需要修改年度人数表
                //1.更新专业和学院名额 进行减少更新,状态3 到 状态-1 所有需要减少名额
                updateAnnuHeadCountReducemQuota(majorNodeMap, parentNodeHeadCount, parentNode, majorId, list, majorNodeHeadCount);
                //2.校验备注
                dto.checkRemark();

                //3.批量更新申请表状态

                list.forEach(e->{
                    //1.更新状态
                    e.setStatus(ApplyStatus.COLLEGE_REJECTED.getCode());
                    //2.更新拒绝备注
                    RemarkDTO remarkDTO =  e.getRemarkDTO();
                    remarkDTO.setCollege(dto.getRemarks());
                    e.setRemarkDTO(remarkDTO);
                });
                if(!this.updateBatchById(list)){
                    throw new ServiceException("更新申请表状态失败");
                }

            }
        });
    }

    /**
     * 更新专业和学院名额 进行减少更新,状态3 到 状态-1  状态4 到 状态 -2或者所有需要减少名额
     * @param majorNodeMap
     * @param parentNodeHeadCount
     * @param parentNode
     * @param majorId
     * @param list
     * @param majorNodeHeadCount
     */
    private void updateAnnuHeadCountReducemQuota(Map<Long, CollegeClass> majorNodeMap, AnnuHeadCount parentNodeHeadCount, CollegeClass parentNode, Long majorId, List<AnnuPrizeApply> list, AnnuHeadCount majorNodeHeadCount) {
        //1.先删除专业的年度人数表的已使用名额
        int useWinningTotal = Integer.parseInt(majorNodeHeadCount.getUseWinningTotal()); // 已使用名额
        int size = list.size();
        int newUseWinningTotal = useWinningTotal - size;
        majorNodeHeadCount.setUseWinningTotal(String.valueOf(newUseWinningTotal));
        if(!annuHeadCountService.updateById(majorNodeHeadCount)){
            throw new ServiceException("专业:"+ majorNodeMap.get(majorId).getCollegeName()+"已使用名额修改失败");
        }
        //2.再删除学院年度表
        int useTotal = Integer.parseInt(parentNodeHeadCount.getUseWinningTotal()); // 学院已使用名额
        int newUseTotal = useTotal - size;
        parentNodeHeadCount.setUseWinningTotal(String.valueOf(newUseTotal));
        if(!annuHeadCountService.updateById(parentNodeHeadCount)){
            throw new ServiceException("学院:"+ parentNode.getCollegeName()+"已使用名额修改失败");
        }
    }

    /**
     * 检查专业和学院名额<br>
     * 专业人数不能超  (人工设定名额)>总获奖人数使用数量(已使用名额)<br>
     * 学院人不能操作  计算名额 > 总获奖人数使用数量(已使用名额)
     *
     * @param majorNodeMap 专业节点 map key:majorId  value:专业节点
     * @param parentNodeHeadCount 学院年度人数
     * @param parentNode 学院节点
     * @param majorId 专业id
     * @param majorNodeHeadCount 专业节点的年度人数表
     */
    private  void checkMajorAndCollegeQuota(Map<Long, CollegeClass> majorNodeMap,
                                            AnnuHeadCount parentNodeHeadCount,
                                            CollegeClass parentNode,
                                            Long majorId,
                                            AnnuHeadCount majorNodeHeadCount) {
        //2.1.1专业人数不能超  (人工设定名额)>总获奖人数使用数量(已使用名额)
        int useWinningTotal = Integer.parseInt(majorNodeHeadCount.getUseWinningTotal()); // 已使用名额
        int winningTotal = Integer.parseInt(majorNodeHeadCount.getWinningTotal()); // 人工名额
        if(winningTotal <= useWinningTotal){
            throw new ServiceException("当前专业:"+ majorNodeMap.get(majorId).getCollegeName()+"; 已经没有名额了");
        }
        //2.1.2学院人不能操作  计算名额 > 总获奖人数使用数量(已使用名额)
        int useTotal = Integer.parseInt(parentNodeHeadCount.getUseWinningTotal()); // 学院已使用名额
        int total = Integer.parseInt(parentNodeHeadCount.getCountWinningTotal()); // 学院总名额
        if (total <= useTotal) {
            throw new ServiceException("当前学院:" + parentNode.getCollegeName() + "; 已经没有名额了");
        }
    }

    /**
     * 审核学生审核状态 状态2 ->状态3 或者 状态2-> 状态0<br>
     * 同时和 状态-1 -> 状态3 或者 状态-1 -> 状态0 情况都一样的
     * @param dto 请求参数
     * @param applyMap  key:专业id value:专业下的申请表集合
     * @param majorNodeHeadCountMap key:专业id value:专业节点的年度人数表
     * @param majorNodeMap key:专业id value:专业节点
     * @param parentNodeHeadCount key:学院id value:学院节点的年度人数表
     * @param parentNode key:学院id value:学院节点
     * @param applyList 需要审核的申请表集合
     */
    private void updateApplied(BatchAuditDto dto,
                               Map<Long, List<AnnuPrizeApply>> applyMap,
                               Map<Long, AnnuHeadCount> majorNodeHeadCountMap,
                               Map<Long, CollegeClass> majorNodeMap,
                               AnnuHeadCount parentNodeHeadCount,
                               CollegeClass parentNode,
                               List<AnnuPrizeApply> applyList) {
        //1.权限校验,批量操作节点,当前用户是否有老师的权限
        checkTeacherNodePermissions( applyList);
        //2.遍历申请表map集合,需要一个一个专业的来操作
        applyMap.forEach((majorId, list) -> {
            // 获取专业节点的年度人数表
            AnnuHeadCount majorNodeHeadCount = majorNodeHeadCountMap.get(majorId);

            //2.1.进行通过操作需要判断人数
            if(dto.getStatus()){
                //2.1.1专业人数不能超  (人工设定名额)>总获奖人数使用数量(已使用名额)
                int useWinningTotal = Integer.parseInt(majorNodeHeadCount.getUseWinningTotal()); // 已使用名额
                int winningTotal = Integer.parseInt(majorNodeHeadCount.getWinningTotal()); // 人工名额
                if(winningTotal <= useWinningTotal){
                    throw new ServiceException("当前专业:"+ majorNodeMap.get(majorId).getCollegeName()+"; 已经没有名额了");
                }
                //2.1.2学院人不能操作  计算名额 > 总获奖人数使用数量(已使用名额)
                int useTotal = Integer.parseInt(parentNodeHeadCount.getUseWinningTotal()); // 学院已使用名额
                int total = Integer.parseInt(parentNodeHeadCount.getCountWinningTotal()); // 学院总名额
                if (total <= useTotal) {
                    throw new ServiceException("当前学院:" + parentNode.getCollegeName() + "; 已经没有名额了");
                }

                //2.1.3再判断 批量审核后人数是否会超出
                int newUseWinningTotal= useWinningTotal + list.size();//专业新的已使用名额
                int newUseTotal = useTotal + list.size(); // 学院新的已使用名额
                //先对比专业人数
                if(winningTotal<=newUseWinningTotal){
                    throw new ServiceException("当前专业:"+ majorNodeMap.get(majorId).getCollegeName()+"名额为:"+winningTotal+",进行审核通过名额为:"+newUseWinningTotal+"已经超出名额上限");
                }
                //再对比学院人数
                if(total<=newUseTotal){
                    throw new ServiceException("当前学院:"+ parentNode.getCollegeName()+"名额为:"+total+",进行审核通过名额为:"+newUseTotal+"已经超出名额上限");
                }

                //3.判断是否符合条件
                checkApplyQualified(list);

                //4.给专业和学院人员表进行 使用名额修改

                majorNodeHeadCount.setUseWinningTotal(String.valueOf(newUseWinningTotal));//专业已使用名额
                parentNodeHeadCount.setUseWinningTotal(String.valueOf(newUseTotal));

                if(!annuHeadCountService.updateById(majorNodeHeadCount)){
                    throw new ServiceException("专业:"+ majorNodeMap.get(majorId).getCollegeName()+"已使用名额修改失败");
                }
                if(!annuHeadCountService.updateById(parentNodeHeadCount)){
                    throw new ServiceException("学院:"+ parentNode.getCollegeName()+"已使用名额修改失败");
                }

                //5.批量更新申请表状态
                list.forEach(e->e.setStatus(ApplyStatus.APPROVED.getCode()));
                if(!this.updateBatchById(list)){
                    throw new ServiceException("更新申请表状态失败");
                }
            }else {
                //校验备注
                dto.checkRemark();
                list.forEach(e->{
                    //1.更新状态
                    e.setStatus(ApplyStatus.REJECTED.getCode());
                    //2.更新拒绝备注
                    RemarkDTO remarkDTO =  e.getRemarkDTO();
                    remarkDTO.setTeacher(dto.getRemarks());
                    e.setRemarkDTO(remarkDTO);
                });
                if(!this.updateBatchById(list)){
                    throw new ServiceException("更新申请表状态失败");
                }
            }
        });
    }


    /**
     * 检查奖学金申请是否合格
     * @param list 奖学金申请列表
     */
    public void checkApplyQualified(List<AnnuPrizeApply> list) {
        List<String> errorMessages = new ArrayList<>();

        // 遍历每个申请记录
        for (AnnuPrizeApply apply : list) {
            // 通过一个方法获取用户信息（学号和姓名），实际可通过Service或DAO获取SysUser对象
            SysUser user = sysUserService.getById(apply.getStudnetUserId());
            List<String> errorDetails = new ArrayList<>();

            // 德育分判断：通过热更新配置获得合格线，使用BigDecimal设置精度到小数点后两位
            BigDecimal configMoral = new BigDecimal(scholarshipConfig.getMoralEducationPoints());
            BigDecimal studentMoral = new BigDecimal(apply.getMoralEducationPoints()).setScale(2, RoundingMode.HALF_UP);
            if (studentMoral.compareTo(configMoral) < 0) {
                errorDetails.add(ErrorType.LOW_MORAL.getMessage());
            }

            // 体测成绩判断
            BigDecimal configPhysical = new BigDecimal(scholarshipConfig.getPhysicalTestScores());
            BigDecimal studentPhysical = new BigDecimal(apply.getPhysicalTestScores()).setScale(2, RoundingMode.HALF_UP);
            if (studentPhysical.compareTo(configPhysical) < 0) {
                errorDetails.add(ErrorType.LOW_PHYSICAL.getMessage());
            }

            // 学生手册分数判断，配置中passTotal表示合格分数线（例如90分）
            BigDecimal passTotal = new BigDecimal(examNacosConfig.getPassTotal());
            BigDecimal studentManual = new BigDecimal(apply.getTotalPoints()).setScale(2, RoundingMode.HALF_UP);
            if (studentManual.compareTo(passTotal) < 0) {
                errorDetails.add(ErrorType.LOW_MANUAL.getMessage());
            }

            // 检查是否挂科
            if (!"N".equalsIgnoreCase(apply.getIsFail())) {
                errorDetails.add(ErrorType.FAIL.getMessage());
            }

            // 检查是否有违规
            if (!"N".equalsIgnoreCase(apply.getIsDisciplinary())) {
                errorDetails.add(ErrorType.DISCIPLINARY.getMessage());
            }

            // 如果该记录存在不合格项，则记录错误信息
            if (!errorDetails.isEmpty()) {
                String err = String.format("学号:%s, 姓名:%s 不合格项: %s",
                        user.getUserName(), user.getNickName(), String.join(", ", errorDetails));
                errorMessages.add(err);
            }
        }

        // 如果存在任何不合格的申请，则统一抛出 ServiceException，异常中包含所有不合格学生的详细信息
        if (!errorMessages.isEmpty()) {
            // 异常信息中可以说明具体哪些地方不合格
            throw new ServiceException("审核不通过: " + errorMessages);
        }
    }



    /**
     * 校验学院节点权限
     * @param applyList 需要判断审核进行权限校验申请表
     */
    private void checkCollegeNodePermissions(List<AnnuPrizeApply> applyList){
        //没有权限的节点
        List<Long> noPermissionsIds = new ArrayList<>();


        applyList.forEach(e->{
            if(!collegeClassService.isNodeBelongsToCollegeUser(e.getCollegeClassId())){
                noPermissionsIds.add(e.getCollegeClassId());
            }
        });

        if(CollUtil.isNotEmpty(noPermissionsIds)){
            List<CollegeClass> classList = collegeClassService.listByIds(noPermissionsIds);

            throw new ServiceException("当前用户没有权限操作以下节点:"+classList.stream().map(CollegeClass::getCollegeName).collect(Collectors.joining(",")));
        }
    };

    /**
     * 校验老师的权限
     * @param applyList 需要判断审核进行权限校验申请表
     */
    private void checkTeacherNodePermissions(List<AnnuPrizeApply> applyList) {
        //没有权限的节点
        List<Long> noPermissionsIds = new ArrayList<>();


        applyList.forEach(e->{
            if(!collegeClassService.isNodeBelongsToTeacher(e.getCollegeClassId())){
                noPermissionsIds.add(e.getCollegeClassId());
            }
        });

        if(CollUtil.isNotEmpty(noPermissionsIds)){
            List<CollegeClass> classList = collegeClassService.listByIds(noPermissionsIds);

            throw new ServiceException("当前用户没有权限操作以下节点:"+classList.stream().map(CollegeClass::getCollegeName).collect(Collectors.joining(",")));
        }
    }


    /**
     * 校验申请表状态是否一致
     * @param dto
     */
    private List<AnnuPrizeApply> checkExistAndTheStatusIsConsistent(BatchAuditDto dto) {
        List<AnnuPrizeApply> applyList = this.lambdaQuery()
                .in(AnnuPrizeApply::getAnnuPrizeApplyId, dto.getIds())
                .list();
        if(dto.getIds().size() != applyList.size()){
            throw new ServiceException("选择的申请表有的不存在,传入数量为:"+ dto.getIds().size()+",实际数量为:"+applyList.size());
        }
        //2.限制申请表状态统一,批量操作只能状态全部一致才可以批量操作
        if(applyList.stream().map(AnnuPrizeApply::getStatus).collect(Collectors.toSet()).size() != 1){
            throw new ServiceException("选择的申请表状态不一致,请选择状态全部一致申请表进行批量操作");
        }
        //3.并且所有申请表都是相同年度
        if(applyList.stream().map(AnnuPrizeApply::getAnnuPrizeId).collect(Collectors.toSet()).size() != 1){
            throw new ServiceException("选择的申请表不是同一个年度,请选择同一个年度的申请进行批量操作");
        }

        //4.权限校验只能一个学一个学院来
        collegeClassService
                .validateSameCollege(
                        applyList.stream()
                                .map(e->e.getCollegeClassId())
                                .distinct()
                                .collect(Collectors.toList()));
        return applyList;
    }

    @Override
    public List<CountScoresImportDto> checkBatchImportScore(MultipartFile file, Long annuPrizeId) {
        //1.读取数据,非空校验,根据学号分组校验;同一学生不能导入两个相同的课程;分数校验和转换(优先转为95分这种) & 是否计算学分绩校验(分数范围100~0)
        List<CountScoresImportDto> dtoList = readBatchImportScore(file);
        //2.校验用户是否当前用户,利用checkBatchImportBaseScore()方法之前写的转换为ScoresImportDto
        List<ScoresImportDto> checkList = dtoList.stream().map(e -> toScoresImportDtoForCountScoresImportDto(e)).collect(Collectors.toList());
        userExistCheck(checkList);
        //4.校验这个学生是否属于当前用户,传入学生的学号集合,利用之前写checkBatchImportBaseScore()方法
        collegeClassService.checkStudentsUser(checkList.stream().map(ScoresImportDto::getUserName).distinct().collect(Collectors.toList()));
        //5.校验年度是否存在，且是否已过期,利用之前写的
        AnnuPrize annuPrize = checkAnnuPrizeExist(annuPrizeId);
        //6.校验当前用户是否存在申请表,利用之前写的
        applyExistCheck(checkList, annuPrizeId,annuPrize);
        return dtoList;
    }

    @Override
    public boolean getBatchImportScoreTemplate(HttpServletResponse response) {
        try {
            ExcelUtils.write(response, "课程成绩导入", "模板", CountScoresImportDto.class, new  ArrayList<>());
        } catch (IOException e) {
            return false;
        }
        return false;
    }


    @Override
    public List<DisciplinaryImportDto> checkDisciplinaryImport(MultipartFile file, Long annuPrizeId) {
        // 读取并校验基础数据
        List<DisciplinaryImportDto> dtoList = readDisciplinaryDto(file);

        // 1. 学号去重校验
        checkUserNameDuplicate(dtoList);

        // 2. 校验用户是否存在
        checkUserExistence(dtoList);

        // 3. 校验评奖年度
        AnnuPrize annuPrize = checkAnnuPrizeExist(annuPrizeId);

        // 4. 校验是否均存在申请记录
        checkApplyExist(dtoList, annuPrizeId , annuPrize);

        return dtoList;
    }

    private List<DisciplinaryImportDto> readDisciplinaryDto(MultipartFile file) {
        List<DisciplinaryImportDto> list = null;
        try {
            list = ExcelUtils.read(file, DisciplinaryImportDto.class);
        }catch (Exception e) {
            throw new ServiceException("exec解析失败");
        }

        if (CollUtil.isEmpty(list)) {
            throw new ServiceException("导入数据不能为空");
        }

        List<String> errors = new ArrayList<>();

        for (int i = 0; i < list.size(); i++) {
            DisciplinaryImportDto dto = list.get(i);
            List<String> rowErrors = new ArrayList<>();

            if (dto.getUserId() == null) {
                rowErrors.add("学号不能为空");
            } else if (dto.getUserId() <= 0) {
                rowErrors.add("学号必须为正整数");
            }

            if (StrUtil.isBlank(dto.getNickName())) {
                rowErrors.add("姓名不能为空");
            }

            if (StrUtil.isBlank(dto.getDisciplinary())) {
                rowErrors.add("违纪情况不能为空");
            }

            if (!rowErrors.isEmpty()) {
                errors.add("第 " + (i+2) + " 行: " + String.join(", ", rowErrors));
            }
        }

        if (!errors.isEmpty()) {
            throw new ServiceException("数据校验失败:\n" + String.join("\n", errors));
        }

        return list;
    }

    private void checkUserNameDuplicate(List<DisciplinaryImportDto> list) {
        Set<Long> seen = new HashSet<>();
        List<String> duplicates = new ArrayList<>();

        for (int i = 0; i < list.size(); i++) {
            Long userId  = list.get(i).getUserId();
            if (!seen.add(userId)) {
                duplicates.add("第 " + (i+2) + " 行: 学号 " + userId  + " 重复");
            }
        }

        if (!duplicates.isEmpty()) {
            throw new ServiceException("数据重复:\n" + String.join("\n", duplicates));
        }
    }

    private void checkUserExistence(List<DisciplinaryImportDto> list) {
        List<Long> userIds = list.stream()
                .map(DisciplinaryImportDto::getUserId)
                .collect(Collectors.toList());

        long dbCount = sysUserService.lambdaQuery()
                .in(SysUser::getUserId,userIds )
                .count();

        if (dbCount != userIds.size()) {
            Set<Long> existNames = sysUserService.lambdaQuery()
                    .select(SysUser::getUserId)
                    .in(SysUser::getUserId, userIds)
                    .list()
                    .stream()
                    .map(SysUser::getUserId)
                    .collect(Collectors.toSet());

            List<String> notFound = list.stream()
                    .filter(dto -> !existNames.contains(dto.getUserId()))
                    .map(dto -> "学号: " + dto.getUserId())
                    .collect(Collectors.toList());

            throw new ServiceException("以下学号不存在:\n" + String.join("\n", notFound));
        }
    }

   /**
    * 校验导出学生是否都存在对应年度的奖学金申请表
     * @param dtoList 导入数据列表
     * @param annuPrizeId 评奖年度ID
     * @param annuPrize 评奖年度对象（用于错误提示）
    */
    private void checkApplyExist(List<DisciplinaryImportDto> dtoList, Long annuPrizeId, AnnuPrize annuPrize) {
        // 1. 收集所有学号
        List<Long> userIds = dtoList.stream()
                .map(DisciplinaryImportDto::getUserId)
                .collect(Collectors.toList());

        // 3. 查询存在的申请表记录
        Set<Long> existUserIds = baseMapper.selectList(
                        new LambdaQueryWrapper<AnnuPrizeApply>()
                                .eq(AnnuPrizeApply::getAnnuPrizeId, annuPrizeId)
                                .in(AnnuPrizeApply::getStudnetUserId, userIds)
                ).stream()
                .map(AnnuPrizeApply::getStudnetUserId)
                .collect(Collectors.toSet());

        // 4. 逐行校验
        List<String> messages = new ArrayList<>();
        int rowIndex = 2;
        for (DisciplinaryImportDto dto : dtoList) {
            final Long userId = dto.getUserId();

            if (userId == null) {
                messages.add(String.format("第%d行：学号[%s]不存在", rowIndex, userId));
            } else if (!existUserIds.contains(userId)) {
                messages.add(String.format("第%d行：学号[%s]未申请[%s]",
                        rowIndex, userId, annuPrize.getAnnuPrizeName()));
            }

            rowIndex++;
        }

        if (!messages.isEmpty()) {
            throw new ServiceException("校验失败：\n" + String.join("\n", messages));
        }
    }
    
    @Override
    @Transactional
    public boolean batchImportDisciplinary(List<DisciplinaryImportDto> dtoList, Long annuPrizeId) {
        List<AnnuPrizeApply> updateList = new ArrayList<>();
        for (DisciplinaryImportDto dto : dtoList) {
            AnnuPrizeApply apply = this.lambdaQuery()
                    .eq(AnnuPrizeApply::getAnnuPrizeId, annuPrizeId)
                    .eq(AnnuPrizeApply::getStudnetUserId, dto.getUserId())
                    .one();
            if (apply != null) {
                apply.setIsDisciplinary("Y");
                apply.setDisciplinary(dto.getDisciplinary()); // 设置具体违纪情况
                updateList.add(apply);
            }
        }
        return this.updateBatchById(updateList);
    }

    @Override
    public boolean getImportDisciplinaryTemplate(HttpServletResponse response) {
        try {
            ExcelUtils.write(response, "违纪情况批量导入", "模板", DisciplinaryImportDto.class, new  ArrayList<>());
        } catch (IOException e) {
            return false;
        }
        return true;
    }

    @Override
    @Transactional
    public boolean batchImportScore(List<CountScoresImportDto> dtoList, Long annuPrizeId) {
        //1.准备基础数据
        // 1.1 按学号分组
        Map<String, List<CountScoresImportDto>> groupedByUserName = dtoList.stream()
                .collect(Collectors.groupingBy(CountScoresImportDto::getUserName));


        //1.2 获取导入信息的用户集合 转为 key:学号 value:用户实体类
        List<SysUser> userList = sysUserService.lambdaQuery().in(SysUser::getUserName, groupedByUserName.keySet()).list();
        // key:学号 value:用户实体类
        Map<String, SysUser> userMap = userList.stream().collect(Collectors.toMap(SysUser::getUserName, e -> e));


        //1.3根据用户id和评奖年度id获取奖学金申请表
        List<AnnuPrizeApply> applyList = this.lambdaQuery()
                .eq(AnnuPrizeApply::getAnnuPrizeId, annuPrizeId)
                .in(AnnuPrizeApply::getStudnetUserId, userList.stream().map(SysUser::getUserId).collect(Collectors.toList()))
                .list();
        //用户id为key value:奖学金申请表实体类
        Map<Long, AnnuPrizeApply> applyMap = applyList.stream().collect(Collectors.toMap(AnnuPrizeApply::getStudnetUserId, e -> e));

        //1.4获取成绩表 再根据申请表id进行分组
        List<Scores> scoresList = scoresService.lambdaQuery()
                .in(Scores::getAnnuPrizeApplyId, applyList.stream().map(AnnuPrizeApply::getAnnuPrizeApplyId).collect(Collectors.toList()))
                .list();
        // key申请表id value:成绩表List集合
        Map<Long, List<Scores>> scoresMap = scoresList.stream().collect(Collectors.groupingBy(Scores::getAnnuPrizeApplyId));

        //2.校验数据库中导入的课程是否重复
        checkDatabaseCourseRepeatImports(groupedByUserName, userMap, applyMap, scoresMap);

        //4.遍历导入集合
        batchImportScores(groupedByUserName, userMap, applyMap, scoresMap);

        //3.批量导入数据
        return true;
    }

    /**
     * 批量导入成绩
     * @param groupedByUserName key:学号 value:成绩集合
     * @param userMap key:学号 value:用户实体类
     * @param applyMap key:用户id value:奖学金申请表实体类
     * @param scoresMap key:申请表id value:成绩集合
     */
    private void batchImportScores(Map<String, List<CountScoresImportDto>> groupedByUserName, Map<String, SysUser> userMap, Map<Long, AnnuPrizeApply> applyMap, Map<Long, List<Scores>> scoresMap) {
        groupedByUserName.forEach((userName, importScoresList) -> {
            //4.1  用户实体类,可以获取用户id
            SysUser sysUser = userMap.get(userName);
            //4.2 根据用户id获取申请表
            AnnuPrizeApply apply = applyMap.get(sysUser.getUserId());
            //4.3根据申请表id获取原本的成绩集合
            List<Scores> scores = scoresMap.get(apply.getAnnuPrizeApplyId());

            //4.4 把原本成绩和导入的成绩进行合并新集合
            List<Scores> newList = CollUtil.newArrayList(); //新集合

            //4.4.1导入集合转换一下
            List<Scores> newScoresList = importScoresList.stream()
                    .map(e -> toScoresFromCountScoresImportDto(e, apply.getAnnuPrizeApplyId()))
                    .collect(Collectors.toList());

            //4.4.2把原本成绩和导入成绩合并到新集合中
            CollUtil.addAll(newList, scores);
            CollUtil.addAll(newList, newScoresList);

            //4.4.3 根据 newList的成绩集合计算新的学分绩写入申请表当中,并且如果存在挂科就写入挂科Y,反正写入N
            BigDecimal bigDecimal = GpaCalcUtil.calculateGpaRoundThirdDigit(newList);//新的学分绩
            //4.4.4 如果存在挂科就写入挂科Y,反之写入N
            boolean fail = GpaCalcUtil.isFAIL(newList);//挂科返回true,无挂科返回false
            apply.setIsFail(fail ? "Y" : "N");
            apply.setCreditCredits(bigDecimal.toString());
            //4.4.5 更新申请表
            if(!this.updateById(apply)){
                throw new ServiceException("学号:"+sysUser.getUserName()+"姓名"+sysUser.getNickName()+"更新奖学金申请表失败");
            }

            if(!scoresService.saveOrUpdateBatch(newList)){
                 throw new ServiceException("学号:"+sysUser.getUserName()+"姓名"+sysUser.getNickName()+"更新奖学金申请表失败");
            }

        });
    }

    /**
     * 将CountScoresImportDto转换为Scores
     * @param dto 导入成绩dto类
     * @param annuPrizeApplyId 奖学金申请表id
     * @return
     */
    public static Scores toScoresFromCountScoresImportDto(CountScoresImportDto dto, Long annuPrizeApplyId) {
        if (dto == null) {
            return null;
        }
        Scores scores = new Scores();
        scores.setAnnuPrizeApplyId(annuPrizeApplyId);
        scores.setSemester(dto.getSemester());
        scores.setCourseName(dto.getCourseName());
        scores.setScores(dto.getScores());
        scores.setCredits(dto.getCredits());
        scores.setGradeCategory(dto.getGradeCategory());
        scores.setIsCreditCredits(dto.getIsCreditCredits());
        return scores;
    }

    /**
     * 检查数据库中课程是否被重复导入<br>
     * 该方法主要用于防止同一课程在数据库中被重复导入，以确保数据的唯一性和准确性<br><br>
     *
     * @param groupedByUserName 按用户名分组的导入数据集合，用于遍历每个用户的导入信息
     * @param userMap 用户名与用户实体的映射，用于获取用户详细信息
     * @param applyMap 申请ID与申请实体的映射，用于获取用户的申请表信息
     * @param scoresMap 申请ID与成绩集合的映射，用于获取已有的成绩数据
     */
    private static void checkDatabaseCourseRepeatImports(Map<String, List<CountScoresImportDto>> groupedByUserName, Map<String, SysUser> userMap, Map<Long, AnnuPrizeApply> applyMap, Map<Long, List<Scores>> scoresMap) {
        // 1. 错误信息集合
        List<String> messages = new ArrayList<>();
        //2.遍历导入集合
        groupedByUserName.forEach((userName, importScoresList) -> {
            //2.1  用户实体类,可以获取用户id
            SysUser sysUser = userMap.get(userName);
            //2.2 根据用户id获取申请表
            AnnuPrizeApply apply = applyMap.get(sysUser.getUserId());
            //2.3根据申请表id获取原本的成绩集合
            List<Scores> scores = scoresMap.get(apply.getAnnuPrizeApplyId());

            //2.4 校验当前用户导入的成绩 和 数据库当中是否有重复的

            // 2.4.1 将数据库中已存在的课程名称存入一个Set中
            Set<String> existingCourses = new HashSet<>();
            if (scores != null) {
                for (Scores score : scores) {
                    existingCourses.add(score.getCourseName());
                }
            }

            // 2.4.2 遍历导入的成绩集合，检查内部重复及与数据库的重复
            Set<String> importedCourses = new HashSet<>();
            // 用于记录当前用户重复导入的课程名称
            Set<String> duplicateCourses = new HashSet<>();

            for (CountScoresImportDto importScore : importScoresList) {
                String courseName = importScore.getCourseName();
                // 如果该课程在导入集合中已经存在或者在数据库中已存在，则记录重复
                if (!importedCourses.add(courseName) || existingCourses.contains(courseName)) {//导入数据重复 和 数据库重复 都记录下来
                    duplicateCourses.add(courseName);
                }
            }

            // 2.4.3 如果当前用户有重复导入的课程，将错误信息记录下来
            if (!duplicateCourses.isEmpty()) {
                for (String dupCourse : duplicateCourses) {
                    messages.add("学号:" + sysUser.getUserName()
                            + " 姓名:" + sysUser.getNickName()
                            + " 重复导入了课程: " + dupCourse);
                }
            }
        });

        // 3. 如果有错误信息，则拼接后抛出异常
        if (!messages.isEmpty()) {
            throw new ServiceException("以下用户的课程存在数据库当中重复导入课程:\n"+String.join(";\n", messages));
        }
    }

    public  ScoresImportDto toScoresImportDtoForCountScoresImportDto(CountScoresImportDto dto) {
        if (dto == null) {
            return null;
        }
        ScoresImportDto scoresImportDto = new ScoresImportDto();
        scoresImportDto.setUserName(dto.getUserName());
        scoresImportDto.setNickName(dto.getNickName());
        return scoresImportDto;
    }

    /**
     * Execl读取和校验数
     * @param file
     * @return
     */
    private  List<CountScoresImportDto> readBatchImportScore(MultipartFile file) {
        List<CountScoresImportDto> dtoList = null;
        try {
            dtoList = ExcelUtils.read(file, CountScoresImportDto.class);
        } catch (Exception e) {
            throw new ServiceException("解析错误");
        }


        if (CollUtil.isEmpty(dtoList)) {
            throw new ServiceException("没有数据");
        }

        //1.错误信息
        List<String> messages = new ArrayList<>();

        for (int i = 0; i < dtoList.size(); i++) {
            CountScoresImportDto dto = dtoList.get(i);
           //记录当前行错误信息
            List<String> rowMessages = new ArrayList<>();
            if (StrUtil.isBlank(dto.getUserName())){
                rowMessages.add("学号不能为空");
            }
            if (StrUtil.isBlank(dto.getNickName())){
                rowMessages.add("姓名不能为空");
            }
            if (StrUtil.isBlank(dto.getSemester())){
                rowMessages.add("学期不能为空");
            }
            if (StrUtil.isBlank(dto.getCourseName())){
                rowMessages.add("课程名称不能为空");
            }
            if (StrUtil.isBlank(dto.getScores())){
                rowMessages.add("分数不能为空");
            }else if (ScoresSrtType.fromScore(dto.getScores()) != null){
                //反正 分数转换 不及格:45 及格:65 中:75 良:85 优:95
                dto.setScores(ScoresSrtType.fromScore(dto.getScores()).getScore());
            }
            if (StrUtil.isBlank(dto.getCredits())){
                rowMessages.add("学分不能为空");
            }
            if (StrUtil.isBlank(dto.getGradeCategory())){
                rowMessages.add("成绩类别不能为空");
            }
            if (StrUtil.isBlank(dto.getIsCreditCredits())){
//                rowMessages.add("是否计算学分绩不能为空");
                dto.setIsCreditCredits("Y");
            }

            if(CollUtil.isNotEmpty(rowMessages)){
                messages.add("第" + (i + 2) + "行："+CollUtil.join(rowMessages,","));
            }
        }

        if(CollUtil.isNotEmpty(messages)){
            throw new ServiceException("数据校验失败："+CollUtil.join(messages,";\n"));
        }


        // 2. 根据学号分组校验：同一学生不能导入两个相同的课程
        Map<String, Set<String>> studentCourseMap = new HashMap<>();
        for (int i = 0; i < dtoList.size(); i++) {
            CountScoresImportDto dto = dtoList.get(i);
            String studentId = dto.getUserName();
            String courseName = dto.getCourseName();

            studentCourseMap.putIfAbsent(studentId, new HashSet<>());
            if (studentCourseMap.get(studentId).contains(courseName)) {
                messages.add("第" + (i + 2) + "行：同一学生不能同时导入两个相同的课程");
            } else {
                studentCourseMap.get(studentId).add(courseName);
            }
        }
        // 3. 分数校验和转换 & 是否计算学分绩校验
        // 正则表达式：匹配0~100之间的数字，允许最多2位小数
        String regex = "^(100(\\.0{1,2})?|\\d{1,2}(\\.\\d{1,2})?)$";

        for (int i = 0; i < dtoList.size(); i++) {
            CountScoresImportDto dto = dtoList.get(i);
            String scoreStr = dto.getScores();

            // 使用枚举进行文字描述转换
            ScoreEnum scoreEnum = ScoreEnum.fromText(scoreStr);
            if (scoreEnum != null) {
                // 文字描述转换为对应数值
                dto.setScores(String.valueOf(scoreEnum.getScore()));
            } else {
                // 按数值字符串进行校验
                if (!scoreStr.matches(regex)) {
                    messages.add("第" + (i + 2) + "行：分数格式不正确，必须是0~100之间的数字，最多两位小数");
                } else {
                    // 再次校验数值是否在0~100范围内
                    try {
                        double scoreVal = Double.parseDouble(scoreStr);
                        if (scoreVal < 0 || scoreVal > 100) {
                            messages.add("第" + (i + 2) + "行：分数值不在0~100范围内");
                        }
                    } catch (NumberFormatException e) {
                        messages.add("第" + (i + 2) + "行：分数格式错误");
                    }
                }
            }

            // 是否计算学分绩校验，仅允许"N"或"Y"（忽略大小写）
            String isCredit = dto.getIsCreditCredits();
            if (!"N".equalsIgnoreCase(isCredit) && !"Y".equalsIgnoreCase(isCredit)) {
                messages.add("第" + (i + 2) + "行：是否计算学分绩数据错误,只能为N或Y");
            }
        }

        if (CollUtil.isNotEmpty(messages)){
            throw new ServiceException("数据校验失败：" + CollUtil.join(messages, ";\n"));
        }

        // 如果没有错误，可以继续后续业务处理，此处返回dtoList作为示例
        return dtoList;
    }

    @Override
    public List<ScoresImportDto> checkBatchImportBaseScore(MultipartFile file,Long annuPrizeId, BaseGrades baseGrades) {
        //1.读取数据,为null和分数正确的数据
        List<ScoresImportDto> dtoList = readScoresImportDto(file);
        //2.学号去重校验
        userNameRepeatTheCheck(dtoList);
        //3.校验用户是否存在
        userExistCheck(dtoList);
        //4.校验这个学生是否属于当前用户,传入学生的学号集合
        collegeClassService.checkStudentsUser(dtoList.stream().map(ScoresImportDto::getUserName).collect(Collectors.toList()));
        //5.校验年度是否存在，且是否已过期
        AnnuPrize annuPrize = checkAnnuPrizeExist(annuPrizeId);
        //6.todo 校验当前用户是否存在申请表
        applyExistCheck(dtoList, annuPrizeId,annuPrize);
        return dtoList;
    }

    private AnnuPrize checkAnnuPrizeExist(Long annuPrizeId) {
        AnnuPrize annuPrize = annuPrizeService.getById(annuPrizeId);
        if (annuPrize == null || annuPrize.getDelFlag().equals("1")) {
            throw new ServiceException("当前评奖年度不存在或已过期");
        }
        return annuPrize;
    }

    /**
     * 校验学生是否存在对应的申请表，并记录错误信息
     * @param dtoList Excel数据列表
     * @param annuPrizeId 评奖年度ID
     */
    private void applyExistCheck(List<ScoresImportDto> dtoList, Long annuPrizeId,AnnuPrize annuPrize) {
        // 1. 收集所有学号
        List<String> userNames = dtoList.stream()
                .map(ScoresImportDto::getUserName)
                .collect(Collectors.toList());

        // 2. 查询对应的用户ID
        List<SysUser> userList = sysUserService.lambdaQuery()
                .in(SysUser::getUserName, userNames)
                .list();
        //map key: 学号，value:用户ID
        Map<String, Long> userNameToUserIdMap = userList.stream()
                .collect(Collectors.toMap(SysUser::getUserName, SysUser::getUserId));

        // 3. 收集用户ID列表
        List<Long> userIds = userList.stream()
                .map(SysUser::getUserId)
                .collect(Collectors.toList());

        // 4. 查询存在的申请表记录 ,根据学生id和评奖年度id1找学生对应申请表
        List<AnnuPrizeApply> applyList = baseMapper.selectList(
                new LambdaQueryWrapper<AnnuPrizeApply>()
                        .eq(AnnuPrizeApply::getAnnuPrizeId, annuPrizeId)
                        .in(AnnuPrizeApply::getStudnetUserId, userIds)
        );
        //map key:用户ID，value:申请表对象
        Map<Long, AnnuPrizeApply> applyMap = applyList.stream().collect(Collectors.toMap(AnnuPrizeApply::getStudnetUserId, e -> e));

        Set<Long> existUserIds = applyList.stream()
                .map(AnnuPrizeApply::getStudnetUserId)
                .collect(Collectors.toSet());

        // 5. 校验并记录错误信息
        List<String> messages = new ArrayList<>();
        for (int i = 0; i < dtoList.size(); i++) {
            ScoresImportDto dto = dtoList.get(i);
            Long userId = userNameToUserIdMap.get(dto.getUserName());
            if (userId == null || !existUserIds.contains(userId)) {
                messages.add("第 " + (i + 2) + " 行：学号:" + dto.getUserName() + "名字:"+dto.getNickName()+"的学生在"+annuPrize.getAnnuPrizeName()+"没有奖学金申请记录\n");
            }else {
                AnnuPrizeApply apply = applyMap.get(userId);
                ApplyStatus applyStatus = ApplyStatus.fromCode(apply.getStatus());
                if (apply == null || !(applyStatus == ApplyStatus.NOT_APPLIED || ApplyStatus.APPLIED == applyStatus) ){
                    messages.add("第 " + (i + 2) + " 行：学号:" + dto.getUserName() + "名字:"+dto.getNickName()+"的学生在"+annuPrize.getAnnuPrizeName()+"的申请状态为:"+applyStatus.getDescription()+"是无法进成绩导入操作,合法导入状态是"+ApplyStatus.NOT_APPLIED.getDescription()+"和"+ApplyStatus.APPLIED.getDescription()+"\n");
                }
            }
        }

        // 6. 抛出异常
        if (!messages.isEmpty()) {
            throw new ServiceException("数据校验失败：" + String.join(";\n ", messages));
        }
    }

    /**
     * 校验用户是否存在，并记录错误信息
     * @param dtoList
     */
    private void userExistCheck(List<ScoresImportDto> dtoList) {
        // 1. 提取 Excel 中的所有学号
        Set<String> userNameSet = dtoList.stream()
                .map(ScoresImportDto::getUserName)
                .collect(Collectors.toSet());

        // 2. 查询数据库中存在的学号
        List<SysUser> userList = sysUserService.lambdaQuery()
                .select(SysUser::getUserName)
                .in(SysUser::getUserName, userNameSet)
                .list();

        List<String> existUserNames = userList
                .stream()
                .map(SysUser::getUserName)
                .collect(Collectors.toList());

        // 3. 找出不存在的学号
        Set<String> existUserSet = new HashSet<>(existUserNames);
        List<String> messages = new ArrayList<>();

        for (int i = 0; i < dtoList.size(); i++) {
            ScoresImportDto dto = dtoList.get(i);
            if (!existUserSet.contains(dto.getUserName())) {
                messages.add("第 " + (i + 2) + " 行：学号 " + dto.getUserName() + " 不存在数据库当中");
            }
        }

        // 4. 如果有错误信息，则抛出异常
        if (!messages.isEmpty()) {
            throw new ServiceException("数据校验失败：" + String.join("; ", messages));
        }
    }

    /**
     * 校验学号重复
     * @param dtoList
     */
    private  void userNameRepeatTheCheck(List<ScoresImportDto> dtoList) {
        // 2. 记录错误信息
        List<String> messages = new ArrayList<>();

        // 3. 用 Set 记录已出现过的学号
        Map<String, Integer> userNameMap = new HashMap<>();

        for (int i = 0; i < dtoList.size(); i++) {
            ScoresImportDto dto = dtoList.get(i);
            String userName = dto.getUserName();// 获取当前行的学号
            if (userNameMap.containsKey(userName)) {
                messages.add("第 " + (i + 2) + " 行：学号 " + userName + " 重复，首次出现于第 " + userNameMap.get(userName) + " 行");
            } else {
                userNameMap.put(userName, i + 2); // 记录学号及其首次出现的行号
            }
        }

        // 4. 如果有重复学号，抛出异常
        if (!messages.isEmpty()) {
            throw new ServiceException("数据校验失败：" + String.join("; ", messages));
        }
    }


    /**
     * 读取导入的数据,不为空
     * @param file
     * @return
     */
    private List<ScoresImportDto> readScoresImportDto(MultipartFile file) {

        List<ScoresImportDto> list = null;
        try {
            list = ExcelUtils.read(file, ScoresImportDto.class);
        }catch (Exception e) {
            throw new ServiceException("exec解析失败");
        }

        if (CollUtil.isEmpty(list)) {
            throw new ServiceException("没有数据无法导入");
        }
        //1.记录错误信息
        List<String> messages = new ArrayList<>();
        //2.允许 0，且最多两位小数的正则表达式
        String scoreRegex = "^(?:0|[1-9]\\d*)(\\.\\d{1,2})?$";

        for (int i = 0; i < list.size(); i++) {
            //当前行错误信息
            List<String> rowMessages = new ArrayList<>();
            ScoresImportDto dto = list.get(i);
            if(StrUtil.isBlank(dto.getUserName())){
                rowMessages.add("学号不能为空");
            }
            if (StrUtil.isBlank(dto.getNickName())){
                rowMessages.add("姓名不能为空");
            }
            if (StrUtil.isBlank(dto.getScore())){
                rowMessages.add("分数不能为空");
            }else if (!dto.getScore().matches(scoreRegex)) {
                rowMessages.add("分数格式不正确，必须是大于等于 0 的数字，最多 2 位小数");
            }
            // 如果当前行有错误信息，加入到 messages
            if (!rowMessages.isEmpty()) {
                messages.add("第 " + (i + 2) + " 行：" + String.join("，", rowMessages));
            }

        }

        // 如果 messages 非空，则抛出异常，返回所有错误信息
        if (!messages.isEmpty()) {
            throw new ServiceException("数据校验失败：" + String.join("; \n", messages));
        }
        return list;
    }

    @Override
    @Transactional
    public boolean batchImportBaseScore(List<ScoresImportDto> dtoList,Long annuPrizeId, BaseGrades baseGrades) {
        //1.获取用户集合
        List<SysUser> userList = sysUserService.lambdaQuery().in(SysUser::getUserName, dtoList.stream().map(ScoresImportDto::getUserName).collect(Collectors.toList())).list();
        //2.英语4级导入(如果英语4级比用户表的高就覆盖原本最高分数)
        if (BaseGrades.FOUR_LEVEL == baseGrades){
            return  fourLevelImport(dtoList,annuPrizeId,userList);
        }else if (BaseGrades.AVERAGE_ENGLISH == baseGrades) { // 英语平均分导入
            return averageEnglishImport(dtoList, annuPrizeId, userList);
        } else if (BaseGrades.MORAL_SCORE == baseGrades) { // 德育分导入
            return moralScoreImport(dtoList, annuPrizeId, userList);
        } else if (BaseGrades.PHYSICAL_TEST == baseGrades) { // 体测导入
            return physicalTestImport(dtoList, annuPrizeId, userList);
        }
        return false;
    }

    @Override
    public boolean getBaseScoreImportTemplate(HttpServletResponse response) {
        try {
            ExcelUtils.write(response, "基础成绩批量导入", "模板", ScoresImportDto.class, new  ArrayList<>());
        } catch (IOException e) {
            return false;
        }
        return true;
    }

    @Override
    @Transactional
    public boolean deleteScoreById(Long id) {
        //1.校验成绩存在
        Scores scores = scoresService.getById(id);
        if (ObjectUtil.isNull(scores)){
            throw new ServiceException("该成绩不存在");
        }

        //2.校验 权限,申请表状态,时间
        AnnuPrizeApply apply = checkDeleteScoreById(id, scores);
        //4.获取当前申请表下面所有的成绩list
        List<Scores> scoresList= scoresService.lambdaQuery()
                     .eq(Scores::getAnnuPrizeApplyId,apply.getAnnuPrizeApplyId())
                     .list();
        //4.1剔除要删除的成绩重新计算学分积 ,计算新的学分绩写入申请表当中,并且如果存在挂科就写入挂科Y,反正写入N
        List<Scores> newScoresList = scoresList.stream().filter(e -> !e.getScoresId().equals(id)).collect(Collectors.toList());
        BigDecimal bigDecimal = GpaCalcUtil.calculateGpaRoundThirdDigit(newScoresList);//新的学分绩
        //4.2 如果存在挂科就写入挂科Y,反之写入N
        boolean fail = GpaCalcUtil.isFAIL(newScoresList);//挂科返回true,无挂科返回false
        apply.setIsFail(fail ? "Y" : "N");
        apply.setCreditCredits(bigDecimal.toString());
        //4.3更新申请表
        boolean update = this.updateById(apply);
        if (!update){
            throw new ServiceException("更新申请表失败");
        }
        //5.删除要删除的申请表
        return this.removeById(id);

    }

    @Override
    public PageDTO<Map<String, Object>> getAnnuPrizeApplyList(StudentAnnuPrizeApplyDto dto) {
        //1.获取年份
        AnnuPrize annuPrize = annuPrizeService.getById(dto.getAnnuPrizeId());
        if(ObjectUtil.isNull(annuPrize)){
            throw new ServiceException("该年份不存在");
        }
        //2.获取用户id
        Long studnetUserId = SecurityUtils.getUserId();
        //3构建条件
        LambdaQueryWrapper<AnnuPrizeApply> queryWrapper = new LambdaQueryWrapper<AnnuPrizeApply>()
                .eq(AnnuPrizeApply::getStudnetUserId, studnetUserId)
                .eq(AnnuPrizeApply::getAnnuPrizeId, dto.getAnnuPrizeId());
        Page<AnnuPrizeApply> page = dto.toMpPageDefaultSortByCreateTimeDesc();
        this.page(page, queryWrapper);

        List<AnnuPrizeApply> applyList = page.getRecords();

        // 4 . 查询关联的成绩数据
        Map<Long, List<Scores>> scoreMap;
        if (CollUtil.isNotEmpty(applyList)) {
            List<Long> applyIds = applyList.stream()
                    .map(AnnuPrizeApply::getAnnuPrizeApplyId)
                    .collect(Collectors.toList());

            scoreMap = scoresMapper.selectList(
                    new LambdaQueryWrapper<Scores>()
                            .in(Scores::getAnnuPrizeApplyId, applyIds)
            ).stream().collect(Collectors.groupingBy(Scores::getAnnuPrizeApplyId));
        }else {
            scoreMap = Collections.emptyMap();
        }

        // 5. 返回分页数据
        return PageDTO.<Map<String, Object>, AnnuPrizeApply>of(page, apply -> {
            Map<String, Object> map = new HashMap<>();
            BeanUtil.copyProperties(apply, map);
            map.put("scores", scoreMap.getOrDefault(apply.getAnnuPrizeApplyId(), Collections.emptyList()));
            return map;
        });
    }

    @Override
    @Transactional
    public boolean submitApply(Long id) {
        //1.校验申请表存在
        AnnuPrizeApply apply = this.getById(id);
        if (ObjectUtil.isNull(apply)){
            throw new ServiceException("该申请表不存在");
        }
        //2.校验属于当前用户
        if (!SecurityUtils.getUserId().equals(apply.getStudnetUserId())){
            throw new ServiceException("当前申请表不属于你,无法提交申请");
        }
        apply.setStatus(ApplyStatus.APPLIED.getCode());
        return  this.updateById(apply);
    }

    @Override
    @Transactional
    public boolean requestCorrectionScore(RequestCorrectionScoreDto dto) {
        // 1. 查询申请记录
        AnnuPrizeApply apply = this.getById(dto.getApplyId());
        if (ObjectUtil.isNull(apply)){
            throw new ServiceException("该申请表不存在");
        }

        // 2. 权限校验（学生只能修改自己的申请）
        if (!SecurityUtils.getUserId().equals(apply.getStudnetUserId())){
            throw new ServiceException("当前申请表不属于你,无权操作他人申请表");
        }

        // 3. 状态校验
        String status = apply.getIsUpdateGrade();
        IsUpdateGradeStatus currentStatus = IsUpdateGradeStatus.fromCode(status);

        //只有状态为2不允许修改(正在申请)
        if (currentStatus == IsUpdateGradeStatus.HAS_APPLICATION) {
            throw new ServiceException("当前已申请修改成绩，无法再次申请");
        }

        //只有状态0、1和3可以修改
        if (currentStatus != IsUpdateGradeStatus.APPLICATION_SUCCESS && currentStatus != IsUpdateGradeStatus.APPLICATION_FAILED && currentStatus != IsUpdateGradeStatus.NOT_APPLIED) {
            throw new ServiceException("非法的申请状态");
        }

        //检查提交的申请材料是否存在(微服务调用)
        for (String imgUrl : dto.getImgUrls()) {
            Response isNull = fileClient.fileIsNull(imgUrl);
            if (isNull.getCode() != 200){
                throw new ServiceException("申请材料中存在图片未成功上传，请检查");
            }
        }

        // 4. 构建当前申请材料
        String material = buildMaterial(dto, apply);

        // 5. 处理历史记录（如果是至少是第二次申请）
        if (apply.getMaterial()!=null) {
            moveCurrentMaterialToHistory(apply);
        }

        // 6. 更新当前申请
        apply.setMaterial(material);
        apply.setIsUpdateGrade("2"); // 标记为已申请

        if(!this.updateById(apply)){
            throw new ServiceException("更新申请表失败");
        }

        //7.辅导员自行根据申请内容去更新成绩
        return true;
    }

    @Override
    @Transactional
    public boolean CorrectionScoreApproval(CorrectionScoreApprovalDto dto) {
        // 1. 获取申请记录
        AnnuPrizeApply apply = this.getById(dto.getApplyId());
        if (ObjectUtil.isNull(apply)) {
            throw new ServiceException("申请表不存在");
        }

        // 2. 权限校验（只有教师角色可操作）
        if (!collegeClassService.isNodeBelongsToTeacher(apply.getCollegeClassId())) {
            throw new ServiceException("无审批权限");
        }


        // 3. 状态校验（必须处于有申请待审批状态）
        if (!IsUpdateGradeStatus.HAS_APPLICATION.getCode().equals(apply.getIsUpdateGrade())) {
            throw new ServiceException("当前状态不可审批:" + IsUpdateGradeStatus.fromCode(apply.getIsUpdateGrade()).getDescription());
        }

        // 4. 处理审批动作
        CorrectionScoreApprovalAction action = CorrectionScoreApprovalAction.fromCode(dto.getAction());
        MaterialDTO materialDTO = apply.getCurrentMaterialDTO();

        // 5. 更新状态和备注
        if (action == CorrectionScoreApprovalAction.PASS) {
            apply.setIsUpdateGrade(IsUpdateGradeStatus.APPLICATION_SUCCESS.getCode());
            materialDTO.setTeacherRemark(StrUtil.blankToDefault(dto.getRemark(), "审核通过"));
        } else {
            apply.setIsUpdateGrade(IsUpdateGradeStatus.APPLICATION_FAILED.getCode());
            materialDTO.setTeacherRemark(StrUtil.blankToDefault(dto.getRemark(), "审核不通过"));
        }

        // 5. 更新申请材料备注
        apply.setCurrentMaterialDTO(materialDTO);

        // 6. 更新申请表
        return this.updateById(apply);
    }

    /**
     * 构建成绩修改申请JSON
     */
    private String buildMaterial(RequestCorrectionScoreDto dto, AnnuPrizeApply apply) {
        Map<String, Object> material = new LinkedHashMap<>(5);

        // 计算序号逻辑
        boolean isMaterialEmpty = StrUtil.isBlank(apply.getMaterial());
        boolean isHistoryEmpty = StrUtil.isBlank(apply.getLevelUrl());
        long sort;
        if (isMaterialEmpty && isHistoryEmpty) {
            sort = 1L; // 首次申请
        } else {
            sort = apply.getCurrentMaterialDTO().getSort() + 1;
        }

        //获取当前日期
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String formattedTime = LocalDateTime.now().format(formatter);

        // 构建申请JSON
        material.put("sort", sort);
        material.put("explain", dto.getExplanation());
        material.put("imgUrls", dto.getImgUrls());
        material.put("teacherRemark", "");//初始化，审核时直接覆盖即可
        material.put("applyTime", formattedTime);

        return JSONUtil.toJsonStr(material);
    }

    /**
     * 转移当前申请到历史记录
     */
    private void moveCurrentMaterialToHistory(AnnuPrizeApply apply) {
        try {
            // 1.获取现有历史记录
            List<MaterialDTO> history = apply.getHistoryMaterialsDTO();

            // 2.添加当前申请信息到历史记录（如果存在）
            if (StrUtil.isNotBlank(apply.getMaterial())) {

                //检查反序列化，避免脏数据
                JSONUtil.parseObj(apply.getMaterial());

                MaterialDTO current = JSONUtil.toBean(apply.getMaterial(), MaterialDTO.class);
                history.add(current);
            }

            // 3.更新历史记录并清空当前
            apply.setHistoryMaterialsDTO(history);
            apply.setMaterial(null); // 清空当前申请
        } catch (Exception e) {
            throw new ServiceException("历史记录转换失败，请检查数据格式");
        }
    }


    /**
     * 根据成绩ID检查并返回对应的申请表对象<br>
     * 此方法主要用于删除成绩前的验证，确保成绩与申请表及学生之间的关联正确，并且符合删除条件
     * @param id 成绩记录的ID
     * @param scores 成绩对象，包含成绩的详细信息
     * @return 返回AnnuPrizeApply对象，表示与成绩关联的申请表
     * @throws ServiceException 如果申请表或学生不存在，或者成绩状态不允许删除，则抛出此异常
     */
    private AnnuPrizeApply checkDeleteScoreById(Long id, Scores scores) {
        //2.获取该成绩的属于申请表
        AnnuPrizeApply apply = this.getById(scores.getAnnuPrizeApplyId());
        if (ObjectUtil.isNull(apply)){
            throw new ServiceException("删除成绩没有查询到对应的申请表,当前该成绩id为:"+ id +" 成绩名称:"+ scores.getCourseName());
        }
        //2.1获取当前申请表的学生
        SysUser user = sysUserService.getById(apply.getStudnetUserId());
        if (ObjectUtil.isNull(user)){
            throw new ServiceException("删除成绩没有查询到对应的学生,当前该成绩id为:"+ id +" 成绩名称:"+ scores.getCourseName());
        }

        //2.2 校验当前成绩的申请状态属于 1和2 其他状态不可以修改,校验当前时间在年度时间范围内容
        checkStatusAndTime(id, apply, scores);

        //3.校验该学生是否属于当前用户的学生
        collegeClassService.checkStudentTeacherRole(Collections.singletonList(user.getUserName()));
        return apply;
    }
    /**
     * 检查申请状态和时间以确定是否可以删除成绩<br>
     * 此方法主要目的是确保只有在特定申请状态和年度时间内，成绩记录才允许被删除<br>
     *
     * @param id 成绩记录的唯一标识符
     * @param apply 成绩的申请信息，包含申请状态和其他相关信息
     * @param scores 成绩信息，包括成绩名称等
     * @throws ServiceException 如果申请状态不允许删除或年度时间不在有效范围内，则抛出此异常
     */
    private void checkStatusAndTime(Long id, AnnuPrizeApply apply, Scores scores) {
        ApplyStatus applyStatus = ApplyStatus.fromCode(apply.getStatus());
        if(ApplyStatus.NOT_APPLIED != applyStatus || ApplyStatus.APPLIED != applyStatus){
            throw new ServiceException("当前该成绩id为:"+ id +" 成绩名称:"+ scores.getCourseName()+" 的申请状态为:"+applyStatus.getDescription()+" 不允许删除,允许删除合法状态为:"+ApplyStatus.NOT_APPLIED.getDescription()+"和"+ApplyStatus.APPLIED.getDescription());
        }
        AnnuPrize annuPrize = annuPrizeService.getById(apply.getAnnuPrizeId());
        if (ObjectUtil.isNull(annuPrize)){
            throw new ServiceException("删除成绩没有查询到对应的年度,当前该成绩id为:"+ id +" 成绩名称:"+ scores.getCourseName());
        }
        if(!annuPrize.isCurrentTimeWithinRange()){
            throw new ServiceException("当前该成绩id为:"+ id +" 成绩名称:"+ scores.getCourseName()+" 年度不在当前年度时间范围内,不允许删除,合法时间为:"+annuPrize.getFormattedTimeRange());
        }
    }

    /**
     * 英语平均分批量导入
     */
    private boolean averageEnglishImport(List<ScoresImportDto> dtoList, Long annuPrizeId, List<SysUser> userList) {
        List<AnnuPrizeApply> updateList = new ArrayList<>();
        for (ScoresImportDto dto : dtoList) {
            // 根据用户名匹配用户
            Optional<SysUser> optionalUser = userList.stream()
                    .filter(user -> user.getUserName().equals(dto.getUserName()))
                    .findFirst();
            if (optionalUser.isPresent()) {
                SysUser user = optionalUser.get();
                // 查询当前评奖年度下该学生的申请记录
                AnnuPrizeApply apply = this.lambdaQuery()
                        .eq(AnnuPrizeApply::getAnnuPrizeId, annuPrizeId)
                        .eq(AnnuPrizeApply::getStudnetUserId, user.getUserId())
                        .one();
                if (apply != null) {
                    // 只更新英语平均分字段
                    apply.setAverageEnglishScore(dto.getScore());
                    updateList.add(apply);
                }
            }
        }
        // 批量更新（假设 updateBatchById 方法内部处理批量更新逻辑）
        return this.updateBatchById(updateList);
    }

    /**
     * 德育分批量导入
     */
    private boolean moralScoreImport(List<ScoresImportDto> dtoList, Long annuPrizeId, List<SysUser> userList) {
        List<AnnuPrizeApply> updateList = new ArrayList<>();
        for (ScoresImportDto dto : dtoList) {
            Optional<SysUser> optionalUser = userList.stream()
                    .filter(user -> user.getUserName().equals(dto.getUserName()))
                    .findFirst();
            if (optionalUser.isPresent()) {
                SysUser user = optionalUser.get();
                AnnuPrizeApply apply = this.lambdaQuery()
                        .eq(AnnuPrizeApply::getAnnuPrizeId, annuPrizeId)
                        .eq(AnnuPrizeApply::getStudnetUserId, user.getUserId())
                        .one();
                if (apply != null) {
                    // 只更新德育分字段（表中字段：moral_education_points）
                    apply.setMoralEducationPoints(dto.getScore());
                    updateList.add(apply);
                }
            }
        }
        return this.updateBatchById(updateList);
    }

    /**
     * 体测批量导入
     */
    private boolean physicalTestImport(List<ScoresImportDto> dtoList, Long annuPrizeId, List<SysUser> userList) {
        List<AnnuPrizeApply> updateList = new ArrayList<>();
        for (ScoresImportDto dto : dtoList) {
            Optional<SysUser> optionalUser = userList.stream()
                    .filter(user -> user.getUserName().equals(dto.getUserName()))
                    .findFirst();
            if (optionalUser.isPresent()) {
                SysUser user = optionalUser.get();
                AnnuPrizeApply apply = this.lambdaQuery()
                        .eq(AnnuPrizeApply::getAnnuPrizeId, annuPrizeId)
                        .eq(AnnuPrizeApply::getStudnetUserId, user.getUserId())
                        .one();
                if (apply != null) {
                    // 只更新体测分字段（表中字段：physical_test_scores）
                    apply.setPhysicalTestScores(dto.getScore());
                    updateList.add(apply);
                }
            }
        }
        return this.updateBatchById(updateList);
    }


    /**
     * 4级成绩批量导入<br>
     * 本方法在申请表 Service 中调用，同时需要更新用户表中的4级成绩（保存历史最高分）以及申请表中对应记录的4级成绩，
     * 申请表中其它字段保持不变，仅更新4级成绩。
     *
     * @param dtoList     导入的成绩数据
     * @param annuPrizeId 评奖年度id
     * @param userList    用户集合
     * @return 是否更新成功
     */
    public boolean fourLevelImport(List<ScoresImportDto> dtoList, Long annuPrizeId, List<SysUser> userList) {
        // 1. 将导入数据转换为Map：key为用户账号（学号），value为4级成绩
        Map<String, String> importScoreMap = dtoList.stream()
                .collect(Collectors.toMap(ScoresImportDto::getUserName, ScoresImportDto::getScore));

        // 用于收集需要更新的用户数据
        List<SysUser> userUpdateList = new ArrayList<>();

        // 用于记录待更新申请表的数据信息（只需要4级成绩、学生id和评奖年度id）
        List<ApplyUpdateInfo> applyUpdateInfoList = new ArrayList<>();

        // 2. 遍历用户，根据用户名匹配导入成绩
        for (SysUser user : userList) {
            String userName = user.getUserName();
            // 获取导入成绩（假设文件中该用户只出现一次）
            String importScoreStr = importScoreMap.get(userName);
            if (importScoreStr == null || importScoreStr.trim().isEmpty()) {
                // 没有导入成绩，不处理
                continue;
            }
            // 用户表中若4级成绩为空，则默认为"0"
            String userScoreStr = (user.getEnglishLevelFour() == null || user.getEnglishLevelFour().trim().isEmpty())
                    ? "0" : user.getEnglishLevelFour().trim();

            // 3. 使用BigDecimal比较数值大小
            BigDecimal importScore = new BigDecimal(importScoreStr.trim());
            BigDecimal userScore = new BigDecimal(userScoreStr);
            String finalScore; // 最终采用的4级成绩
            if (importScore.compareTo(userScore) > 0) {
                // 如果导入成绩更高，则更新用户表中的记录
                finalScore = importScoreStr.trim();
                user.setEnglishLevelFour(finalScore);
                userUpdateList.add(user);
            } else {
                // 否则采用用户表中的历史最高成绩
                finalScore = userScoreStr;
            }

            // 收集待更新申请表的记录信息（只需要学生id、评奖年度id和最新4级成绩）
            ApplyUpdateInfo updateInfo = new ApplyUpdateInfo();
            updateInfo.setAnnuPrizeId(annuPrizeId);
            updateInfo.setStudnetUserId(user.getUserId());
            updateInfo.setEnglishLevelFour(finalScore);
            applyUpdateInfoList.add(updateInfo);
        }

        // 4. 批量更新用户表和申请表
        try {
            // 更新用户表：假设存在 sysUserService 进行批量更新
            if (!userUpdateList.isEmpty()) {
                sysUserService.updateBatchById(userUpdateList);
            }

            // 更新申请表：仅更新englishLevelFour字段，其他数据保持不变
            if (!applyUpdateInfoList.isEmpty()) {
                for (ApplyUpdateInfo info : applyUpdateInfoList) {
                    // 构造更新条件（根据评奖年度id和学生id锁定记录）
                    QueryWrapper<AnnuPrizeApply> updateWrapper = new QueryWrapper<>();
                    updateWrapper.eq("annu_prize_id", info.getAnnuPrizeId())
                            .eq("studnet_user_id", info.getStudnetUserId());
                    // 构造更新数据对象，仅设置englishLevelFour字段
                    AnnuPrizeApply updateData = new AnnuPrizeApply();
                    updateData.setEnglishLevelFour(info.getEnglishLevelFour());
                    // 调用更新方法，仅更新匹配记录的englishLevelFour字段
                    baseMapper.update(updateData, updateWrapper);
                }
            }
        } catch (Exception e) {
            log.error("批量导入4级成绩失败", e);
            return false;
        }
        return true;
    }

}

