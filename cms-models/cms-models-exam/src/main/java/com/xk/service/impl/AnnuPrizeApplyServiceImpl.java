package com.xk.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cms.common.core.exception.ServiceException;
import com.cms.common.core.utils.ExcelUtils;
import com.cms.system.api.domain.pojo.SysUser;
import com.xk.entity.*;
import com.xk.enums.ApplyStatus;
import com.xk.enums.BaseGrades;
import com.xk.enums.ScoresSrtType;
import com.xk.mapper.AnnuPrizeApplyMapper;
import com.xk.pojo.dto.ApplyUpdateInfo;
import com.xk.pojo.dto.CountScoresImportDto;
import com.xk.pojo.dto.ScoresImportDto;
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

        // 4. 查询存在的申请表记录
        List<AnnuPrizeApply> applyList = baseMapper.selectList(
                new LambdaQueryWrapper<AnnuPrizeApply>()
                        .select(AnnuPrizeApply::getStudnetUserId)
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
                if (apply == null || applyStatus != ApplyStatus.NOT_APPLIED || ApplyStatus.APPLIED != applyStatus ){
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
        return CollUtil.isEmpty(list)?CollUtil.toList():list;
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

