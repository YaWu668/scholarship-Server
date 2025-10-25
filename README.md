# 基于SpringCloud的考优奖助系统：

## 1.主要业务功能

- 学生手册 + 奖学金申请 的核心功能
- 管理员的功能
  - 主页
  - 用户管理
    - 用户列表
        - 用户信息批量导入
        - 批量重置密码
        - 批量删除
        - 用户查询
        - 用户封号
    - 角色列表
      - 角色列表 
      - 权限的管理
      - 批量绑定角色和解绑角色
      - 当个用户的解绑
  - 学院结构列表管理
    - 学院树节点添加和删除,编辑
    - 批量导入老师和学生绑定组织
    - 节点查看人员列表和全部查询人员列表
    - 节点层级:学院->年级->专业->班级
  - 奖学金管理
    - 奖学金学年管理
      - 创建评奖年度
        - 设置评奖年度的时间,只有规定时间内才可以进行申请操作
        - 设置可以参加年度的年级,只有年级节点可以进行设置
        - 必须设置绑定学生手册年度(申请奖学金条件就是学生手册考试通过)
      - 删除评奖年度
      - 根据年度进行批量导入违纪情况(只有违纪情况,就不可以申请奖学金,并且审核不难通过)
      - 批量导入成绩(基础成绩不参加排名计算,课程成绩会进行排名计算)
        - 基础成绩(有两种类型分数,一种过线优先队列,一种不过线不能进行申请奖学金)
          - 英语4级(通过的分数线,会进行一个优先队列)
          - 英语平均分(通过的分数线,会进行一个优先队列)
          - 体测成绩(不通过分数线,不能申请奖学金)
          - 德育分(不通过分数线,不能申请奖学金)
        - 课程成绩
          - 批量导入的表头: 学号,姓名,学期,课程名称,分数,学分,成绩类别,是否计算学分绩(N代表:不计算,Y代表:计算,不填留空默认为Y)
    - 评奖人数管理(会根据奖学金年度自动生成)
      - 根据奖学金年度来设置评奖人数,只能给学院和专业进行设置
      - 列表头: 学院树结构名称(学院,年级,专业,没有班级),学院结构数节点类型,评奖的学生人数,人工设定名额,系统计算名额,总获奖人数使用名额(整个学院综合不可以超出这个名额),特等奖名额,一等奖名额,二等奖名额,三等奖名额
      - 每个学院节点都可以查看人员列表
      - 进行排名的基础单位同年级同专业,进行名次排名(系统根据规则自动排名)
        - 排名列表表头:排名,学号,姓名,学分绩,英语4级,英语平均分,学生手册分数,德育分,课程成绩(这个是动态列表根据导入成绩自动生成),是否违纪,违纪说明,是否挂科,状态,是否申请修改成绩,奖项等级,成绩材料证明,能改成绩材料说明,拒绝理由,操作
        - 批量通过审核
        - 批量拒绝审核
        - 多条件查询
  - 学生考试管理
    - 学生手册年度列表
      - CRUD进行学生手册考试年度
      - 时间设置,同一个时间段内只能出现一个考试,不能出现交集
      - 在规定时间内才可以进行考试
    - 学生考试成绩列表
      - 查询学生的成绩列表
      - 还可以对学生的成绩进行删除,只有合法状态才可以进行删除
    - 学生考试资格列表(考试年度创建,考试资格需要手动导入才可以)
      - 查询考试资格列表
      - 批量导入学生的考试资格
  - 题目列表
    - 考试题目的CRUD
    - 题目类型(单选题,判断题,多选题)
    - 可以批量导入
  - 系统参数列表
    - 用户管理-账号初始密码
  - 在线用户列表

## 2.主要模块

1. 登录认证模块:cms-auth
2. 网关模块:cms-gateway
3. 核心业务模块:cms-models-exam
4. 文件模块:cms-models-file
5. 系统功能模块:cms-models-system

## SQL表

```sql
/*
 Navicat Premium Data Transfer

 Source Server         : 4H16G-vpn
 Source Server Type    : MySQL
 Source Server Version : 80020
 Source Host           : 172.17.0.4:3306
 Source Schema         : cms-plus

 Target Server Type    : MySQL
 Target Server Version : 80020
 File Encoding         : 65001

 Date: 25/10/2025 18:02:56
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for q_annu_head_count
-- ----------------------------
DROP TABLE IF EXISTS `q_annu_head_count`;
CREATE TABLE `q_annu_head_count`  (
  `annu_head_count_id` bigint NOT NULL AUTO_INCREMENT COMMENT '年度人数id',
  `count_type` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'C' COMMENT '类型 C表示:学院  M表示:专业(同年级同专业)',
  `college_class_id` bigint NOT NULL COMMENT '关联结构表的id(设置学院或者同专业同年级的id 就学院id 或者 专业id)',
  `annu_prize_id` bigint NOT NULL COMMENT '评奖年度表的id',
  `total` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '0' COMMENT '总人数(包含子节点)',
  `winning_total` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '0' COMMENT '获奖总人数(人工设定名额) ps:学院类型这个值无效  一开始年级的 人工名额 = 计算名额,因为年级会四合五入 , 年级人工和超出学院的总人数就不可以 评奖,                              ',
  `count_winning_total` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '0' COMMENT '获奖总人数(系统自动计算,学院计算只会计算舍) 学院的子节点 所有人工设定名额和 超出这个值就无法进行人数评奖',
  `use_winning_total` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '0' COMMENT '总获奖人数使用数量(已使用名额)  ',
  `grand_prize` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '0' COMMENT '特等奖人数(只计算名额数量)',
  `first_prize` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '0' COMMENT '一等奖人数(只计算名额数量)',
  `second_prize` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '0' COMMENT '二等奖人数(只计算名额数量)',
  `third_prize` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '0' COMMENT '三等奖人数(只计算名额数量)',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  PRIMARY KEY (`annu_head_count_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5007 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '年度人数表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for q_annu_prize
-- ----------------------------
DROP TABLE IF EXISTS `q_annu_prize`;
CREATE TABLE `q_annu_prize`  (
  `annu_prize_id` bigint NOT NULL AUTO_INCREMENT COMMENT '评奖年度id',
  `annu_prize_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '评奖年度名称',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NOT NULL COMMENT '结束时间',
  `year_type_id` bigint NOT NULL COMMENT '关联学生手册的年度id',
  `grade_level_required` json NOT NULL COMMENT '需要年级[2022级,2021级,2020级] 因为评奖只有 会 大一到大四才会,只能有3个年级才可以进行,返回列表最新创建年级列表',
  `node_id` json NULL COMMENT '存储需要年级的节点id,这个不需要传入,会根据需要传入的年级自动转为节点id 存储格式: [11,222,333]',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  PRIMARY KEY (`annu_prize_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2109 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '评奖年度表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for q_annu_prize_apply
-- ----------------------------
DROP TABLE IF EXISTS `q_annu_prize_apply`;
CREATE TABLE `q_annu_prize_apply`  (
  `annu_prize_apply_id` bigint NOT NULL AUTO_INCREMENT COMMENT '奖学金申请表id',
  `annu_prize_id` bigint NOT NULL COMMENT '评奖年度id',
  `studnet_user_id` bigint NOT NULL COMMENT '学生表的id',
  `college_class_id` bigint NOT NULL COMMENT '班级的id',
  `major_id` bigint NOT NULL COMMENT '专业的id',
  `english_level_four` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '4级分数(从用户表当中cv),修改时候同时修改用户表的4级成绩',
  `is_update_grade` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '1' COMMENT '是否申请修改成绩(在奖学金的未申请和已申请状态进行修改) 0:申请失败(可以重复申请) 1:表示: 没有申请  2:有申请   3:申请成功',
  `update_remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '' COMMENT ' 这个参数,废弃不使用',
  `material` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '当前申请修改成绩的材料和说明,第一次申请的需要判断 当前字段(material) 是否存在记录和 历史记录字段(level_url)是否存在记录,来进行判断是第几次申请,如果是第一次就直接 在material字段进行存储操作,如果不是第一次就把material字段数据添加到level_url的历史记录数组当中\n\n格式案例\n\n	{\n	\"sort\":1, // 排序参数(默认从1开始)\n	\"explain\":\"说明1\", //学生申请修改说明\n	\"imgUrls\":[\"图片的URL1\",\"图片的URL2\",\"图片的URL3\"], //材料URL地址\n	\"teacherRemark\":\"老师的历史备注1\" //老师的历史备注信息(审核通过没有,审核不通过就没有)\n	}\n  ',
  `level_url` json NULL COMMENT '申请修改成绩的历史记录: \n  只有进行第二次申请的时候,会把第一次的申请记录进行存储\n  格式案例:\n  [\n	//存储每次申请修改成绩的记录,存储所有历史记录\n	{\n	\"sort\":1, // 排序参数(默认从1开始)\n	\"explain\":\"说明1\", //学生申请修改说明\n	\"imgUrls\":[\"图片的URL1\",\"图片的URL2\",\"图片的URL3\"], //材料URL地址\n	\"teacherRemark\":\"老师的历史备注1\" //老师的历史备注信息(审核通过没有,审核不通过就没有)\n	},\n	{\n	\"sort\":2, // 排序参数(默认从1开始)\n	\"explain\":\"说明2\", //学生申请修改说明\n	\"imgUrls\":[\"图片的URL4\",\"图片的URL5\",\"图片的URL6\"], //材料URL地址\n	\"teacherRemark\":\"老师的历史备注2\" //老师的历史备注信息(审核通过没有,审核不通过就没有)\n	}\n]',
  `status` char(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '1' COMMENT '项目状态(基础条件符合才可以申请否则不可以申请)  -2:学校  -1:学院拒绝    0:驳回(根据条件系统自动判断,不合格直接驳回,老师也可以手动添加为通过) 1:未申请 2:已申请(没有问题申请,辅导员审核)  3:通过(也可以手动剔除为驳回,学院待审核) 4:学院通过(学院待审核)  5.申请成2功',
  `moral_education_points` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '0' COMMENT '德育分 nacos设置85',
  `is_fail` char(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'N' COMMENT '是否挂科 N无挂科 Y有挂科 (无挂科/缓考(个人原因)/旷考/补考/取消),根据导入分数进行判断,有就直接写为Y,或者手动加入成绩',
  `is_disciplinary` char(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'N' COMMENT '是否有违规 默认N,  N代没有违规  Y代表有违规',
  `disciplinary` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '违纪情况,只要有违纪记录,存在不可以评奖',
  `physical_test_scores` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '0' COMMENT '体测成绩 (只能导入一次) nacos设置60',
  `credit_credits` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '0.00' COMMENT '学分积(成绩变化一次计算一次)',
  `total_points` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '学手册分数(90为合格)',
  `average_english_score` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '0' COMMENT '平均英语成绩 nacos设置70',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  `remark` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '备注审核不通过内容,格式如下{  \"teacher\":\"老师审核不通过的备注\",\"college\":\"学院审核不通过备注\",\"admin\":\"学校审核不同备注\"}',
  PRIMARY KEY (`annu_prize_apply_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1763 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '奖学金申请表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for q_not_credit_credits
-- ----------------------------
DROP TABLE IF EXISTS `q_not_credit_credits`;
CREATE TABLE `q_not_credit_credits`  (
  `not_credit_credits_id` bigint NOT NULL AUTO_INCREMENT COMMENT '不参与计算学分积课程id',
  `course_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '课程名称',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  PRIMARY KEY (`not_credit_credits_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '不参与计算学分积课程' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for q_scores
-- ----------------------------
DROP TABLE IF EXISTS `q_scores`;
CREATE TABLE `q_scores`  (
  `scores_id` bigint NOT NULL AUTO_INCREMENT COMMENT '成绩表id',
  `annu_prize_apply_id` bigint NOT NULL COMMENT '奖学金申请表的id',
  `semester` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '学期',
  `course_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '课程名称',
  `scores` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '分数所有文字分数都默认为0,导入时候存在 不及格:45 及格:65 中:75 良:85 优:95 其他导入成绩全部为0分 并且给当前用户记录挂科',
  `credits` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '学分 ',
  `grade_category` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '成绩类别 只有<正考>参与计算 还存在重修',
  `is_credit_credits` char(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'N' COMMENT '是否计算学分积 N代表:不计算,Y代表:计算',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  PRIMARY KEY (`scores_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 538 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '成绩表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_config
-- ----------------------------
DROP TABLE IF EXISTS `sys_config`;
CREATE TABLE `sys_config`  (
  `config_id` int NOT NULL AUTO_INCREMENT COMMENT '参数主键',
  `config_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '参数名称',
  `config_key` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '参数键名',
  `config_value` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '参数键值',
  `config_type` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'N' COMMENT '系统内置（Y是 N否）',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`config_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 108 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '参数配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_dept
-- ----------------------------
DROP TABLE IF EXISTS `sys_dept`;
CREATE TABLE `sys_dept`  (
  `dept_id` bigint NOT NULL AUTO_INCREMENT COMMENT '部门id',
  `parent_id` bigint NULL DEFAULT 0 COMMENT '父部门id',
  `ancestors` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '祖级列表',
  `dept_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '部门名称',
  `dept_type` varchar(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '2' COMMENT '部门类型(0集团 1分公司 2 部门 3二级部门)',
  `order_num` int NULL DEFAULT 0 COMMENT '显示顺序',
  `leader` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '负责人',
  `phone` varchar(11) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系电话',
  `email` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '邮箱',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '部门状态（0正常 1停用）',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '删除标志（0代表存在 2代表删除）',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`dept_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 205 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '部门表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_dict_data
-- ----------------------------
DROP TABLE IF EXISTS `sys_dict_data`;
CREATE TABLE `sys_dict_data`  (
  `dict_code` bigint NOT NULL AUTO_INCREMENT COMMENT '字典编码',
  `dict_sort` int NULL DEFAULT 0 COMMENT '字典排序',
  `dict_label` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '字典标签',
  `dict_value` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '字典键值',
  `dict_type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '字典类型',
  `css_class` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '样式属性（其他样式扩展）',
  `list_class` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '表格回显样式',
  `is_default` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'N' COMMENT '是否默认（Y是 N否）',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`dict_code`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 164 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '字典数据表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_dict_type
-- ----------------------------
DROP TABLE IF EXISTS `sys_dict_type`;
CREATE TABLE `sys_dict_type`  (
  `dict_id` bigint NOT NULL AUTO_INCREMENT COMMENT '字典主键',
  `dict_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '' COMMENT '字典名称',
  `dict_type` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '' COMMENT '字典类型',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`dict_id`) USING BTREE,
  UNIQUE INDEX `dict_type`(`dict_type` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 127 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '字典类型表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_job
-- ----------------------------
DROP TABLE IF EXISTS `sys_job`;
CREATE TABLE `sys_job`  (
  `job_id` bigint NOT NULL AUTO_INCREMENT COMMENT '任务ID',
  `job_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '' COMMENT '任务名称',
  `job_group` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'DEFAULT' COMMENT '任务组名',
  `invoke_target` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '调用目标字符串',
  `cron_expression` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT 'cron执行表达式',
  `misfire_policy` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '3' COMMENT '计划执行错误策略（1立即执行 2执行一次 3放弃执行）',
  `concurrent` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '1' COMMENT '是否并发执行（0允许 1禁止）',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '状态（0正常 1暂停）',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '备注信息',
  PRIMARY KEY (`job_id`, `job_name`, `job_group`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 100 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '定时任务调度表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_job_log
-- ----------------------------
DROP TABLE IF EXISTS `sys_job_log`;
CREATE TABLE `sys_job_log`  (
  `job_log_id` bigint NOT NULL AUTO_INCREMENT COMMENT '任务日志ID',
  `job_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '任务名称',
  `job_group` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '任务组名',
  `invoke_target` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '调用目标字符串',
  `job_message` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '日志信息',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '执行状态（0正常 1失败）',
  `exception_info` varchar(2000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '异常信息',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`job_log_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '定时任务调度日志表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_logininfor
-- ----------------------------
DROP TABLE IF EXISTS `sys_logininfor`;
CREATE TABLE `sys_logininfor`  (
  `info_id` bigint NOT NULL AUTO_INCREMENT COMMENT '访问ID',
  `user_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '用户账号',
  `ipaddr` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '登录IP地址',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '登录状态（0成功 1失败）',
  `msg` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '提示信息',
  `access_time` datetime NULL DEFAULT NULL COMMENT '访问时间',
  `type` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '操作类型 (0登录 1退出)',
  PRIMARY KEY (`info_id`) USING BTREE,
  INDEX `idx_sys_logininfor_s`(`status` ASC) USING BTREE,
  INDEX `idx_sys_logininfor_lt`(`access_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2027 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '系统访问记录' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_menu
-- ----------------------------
DROP TABLE IF EXISTS `sys_menu`;
CREATE TABLE `sys_menu`  (
  `menu_id` bigint NOT NULL AUTO_INCREMENT COMMENT '菜单ID',
  `menu_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '菜单名称',
  `parent_id` bigint NULL DEFAULT 0 COMMENT '父菜单ID',
  `order_num` int NULL DEFAULT 0 COMMENT '显示顺序',
  `path` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '路由地址',
  `component` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '组件路径',
  `query` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '路由参数',
  `is_frame` int NULL DEFAULT 1 COMMENT '是否为外链（0是 1否）',
  `is_cache` int NULL DEFAULT 0 COMMENT '是否缓存（0缓存 1不缓存）',
  `menu_type` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '菜单类型（M目录 C菜单 F按钮）',
  `visible` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '菜单状态（0显示 1隐藏）',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '菜单状态（0正常 1停用）',
  `perms` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '权限标识',
  `icon` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '#' COMMENT '菜单图标',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '备注',
  PRIMARY KEY (`menu_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2005 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '菜单权限表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_oper_log
-- ----------------------------
DROP TABLE IF EXISTS `sys_oper_log`;
CREATE TABLE `sys_oper_log`  (
  `oper_id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志主键',
  `title` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '模块标题',
  `business_type` int NULL DEFAULT 0 COMMENT '业务类型（0其它 1新增 2修改 3删除）',
  `method` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '方法名称',
  `request_method` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '请求方式',
  `operator_type` int NULL DEFAULT 0 COMMENT '操作类别',
  `oper_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '操作人员',
  `oper_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '请求URL',
  `oper_ip` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '主机地址',
  `oper_location` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '操作地点',
  `oper_param` varchar(2000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '请求参数',
  `json_result` varchar(2000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '返回参数',
  `status` int NULL DEFAULT 0 COMMENT '操作状态（0正常 1异常）',
  `error_msg` varchar(2000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '错误消息',
  `oper_time` datetime NULL DEFAULT NULL COMMENT '操作时间',
  `cost_time` bigint NULL DEFAULT 0 COMMENT '消耗时间',
  PRIMARY KEY (`oper_id`) USING BTREE,
  INDEX `idx_sys_oper_log_bt`(`business_type` ASC) USING BTREE,
  INDEX `idx_sys_oper_log_s`(`status` ASC) USING BTREE,
  INDEX `idx_sys_oper_log_ot`(`oper_time` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 236453 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '操作日志记录' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_post
-- ----------------------------
DROP TABLE IF EXISTS `sys_post`;
CREATE TABLE `sys_post`  (
  `post_id` bigint NOT NULL AUTO_INCREMENT COMMENT '岗位ID',
  `post_code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '岗位编码',
  `post_type` varchar(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '0' COMMENT '岗位类别(0岗位 1中层 2高层)',
  `post_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '岗位名称',
  `post_sort` int NOT NULL DEFAULT 0 COMMENT '显示顺序',
  `responsibility` varchar(300) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '岗位职责',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`post_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '岗位信息表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_role
-- ----------------------------
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role`  (
  `role_id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色名称',
  `role_key` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色权限字符串',
  `role_sort` int NOT NULL COMMENT '显示顺序',
  `data_scope` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '2' COMMENT '数据范围（1：全部数据权限 2：自定数据权限 3：本部门数据权限 4：本部门及以下数据权限）',
  `menu_check_strictly` tinyint(1) NULL DEFAULT 1 COMMENT '菜单树选择项是否关联显示',
  `dept_check_strictly` tinyint(1) NULL DEFAULT 1 COMMENT '部门树选择项是否关联显示',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '角色状态（0正常 1停用）',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '删除标志（0代表存在 2代表删除）',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`role_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 108 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色信息表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_role_dept
-- ----------------------------
DROP TABLE IF EXISTS `sys_role_dept`;
CREATE TABLE `sys_role_dept`  (
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `dept_id` bigint NOT NULL COMMENT '部门ID',
  PRIMARY KEY (`role_id`, `dept_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色和部门关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_role_menu
-- ----------------------------
DROP TABLE IF EXISTS `sys_role_menu`;
CREATE TABLE `sys_role_menu`  (
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `menu_id` bigint NOT NULL COMMENT '菜单ID',
  PRIMARY KEY (`role_id`, `menu_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色和菜单关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_user
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user`  (
  `user_id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `user_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '用户账号, (学生就学号, 老师就是工号)',
  `password` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '' COMMENT '密码',
  `nick_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '用户姓名,学生姓名或者教师姓名',
  `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '帐号状态（0正常 1停用）',
  `user_type` varchar(2) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '00' COMMENT '用户类型（00系统用户）',
  `email` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '' COMMENT '用户邮箱',
  `phonenumber` varchar(11) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '' COMMENT '手机号码',
  `sex` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '用户性别（0男 1女 2未知）',
  `avatar` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '头像地址',
  `grade` int NULL DEFAULT NULL COMMENT '年级 如:2021级',
  `school_name` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '学院名称',
  `school_num` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '学院编码',
  `major_name` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '专业名称',
  `major_num` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '专业编码',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  `login_ip` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '最后登录IP',
  `login_date` datetime NULL DEFAULT NULL COMMENT '最后登录时间',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '备注',
  `dept_id` bigint NULL DEFAULT NULL COMMENT '部门ID',
  `date_of_hire` date NULL DEFAULT NULL COMMENT '入职日期',
  `leader` bigint NULL DEFAULT NULL COMMENT '上级领导',
  `personnel_type` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '人员类型(0 合同员 1派遣工 2实习生 3临时工)',
  `id_number` varchar(18) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '身份证',
  `we_chat_id` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '微信账号',
  `qq_id` varchar(11) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'QQ账号',
  `birthday` date NULL DEFAULT NULL COMMENT '出生日期',
  `marital_status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '婚姻状况(0未婚 1已婚 2离异 3丧偶)',
  `household_type` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '户口类型（0农村 1城市 2流动）',
  `address` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系地址',
  `fertility_status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '生育状况(0已育 1未育 2已结扎 3已绝育 4不孕)',
  `english_level_four` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '英语4级(只存储最高成绩)',
  PRIMARY KEY (`user_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 21612176 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户信息表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_user_post
-- ----------------------------
DROP TABLE IF EXISTS `sys_user_post`;
CREATE TABLE `sys_user_post`  (
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `post_id` bigint NOT NULL COMMENT '岗位ID',
  PRIMARY KEY (`user_id`, `post_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户与岗位关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for sys_user_role
-- ----------------------------
DROP TABLE IF EXISTS `sys_user_role`;
CREATE TABLE `sys_user_role`  (
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  PRIMARY KEY (`user_id`, `role_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户和角色关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for t_answer_sheet
-- ----------------------------
DROP TABLE IF EXISTS `t_answer_sheet`;
CREATE TABLE `t_answer_sheet`  (
  `answer_sheet_id` bigint NOT NULL AUTO_INCREMENT COMMENT '答题卡id',
  `user_id` bigint NOT NULL COMMENT '学生的id',
  `student_answer` json NULL COMMENT '学生的答案 单选题[1],多选题[2,3],判断题[0],没有答题就是null',
  `correct` json NOT NULL COMMENT '正确答案 示例, 0表示A , 1表示B , 2表示C ,  3表示D, 判断题,  0表示对, 1表示错, 存储格式,:单选题[1], 多选题[0, 2, 3], 判断题[0]',
  `text_context` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '题目内容',
  `arr_options` json NULL COMMENT '题目选项, 使用数组存储题目选项 [\"A.选项1\", \"B.选项2\",\"C.选项3\", \"D.选项4\"],如果是判断题不需要这个',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `create_by` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人的用户id',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间有数据修改会自动更新',
  `update_by` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人的用户id',
  `question_type` bigint NOT NULL COMMENT '问题类型',
  PRIMARY KEY (`answer_sheet_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1894 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '答题卡表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for t_college_class
-- ----------------------------
DROP TABLE IF EXISTS `t_college_class`;
CREATE TABLE `t_college_class`  (
  `college_class_id` bigint NOT NULL AUTO_INCREMENT COMMENT '班级表的id(新名字:节点ID)',
  `parent_id` bigint NULL DEFAULT NULL COMMENT '父节点ID',
  `type` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'C' COMMENT '节点类型( C表示:学院   Y表示:年级 M表示:专业 G表示:班级)',
  `college_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '班级的名称, (新名称:节点名称)',
  `create_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`college_class_id`) USING BTREE COMMENT '主键：节点唯一标识',
  UNIQUE INDEX `unique_node`(`parent_id` ASC, `college_name` ASC) USING BTREE COMMENT '唯一约束：同一父节点下不允许重复的子节点名称',
  CONSTRAINT `fk_parent` FOREIGN KEY (`parent_id`) REFERENCES `t_college_class` (`college_class_id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 3229 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '班级表(新名字:学校层结构级表)' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for t_exam_eligibility
-- ----------------------------
DROP TABLE IF EXISTS `t_exam_eligibility`;
CREATE TABLE `t_exam_eligibility`  (
  `exam_eligibility_id` bigint NOT NULL AUTO_INCREMENT COMMENT '考试资格表的id',
  `user_id` bigint NOT NULL COMMENT '用户表的id',
  `user_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '用户账号, (学生就学号, 老师就是工号)',
  `nick_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '用户姓名,学生姓名或者教师姓名',
  `year_type_id` bigint NOT NULL COMMENT '年度表的id',
  `year_type_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '年度表的名字',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `create_by` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人的用户id',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间有数据修改会自动更新',
  `update_by` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人的用户id',
  PRIMARY KEY (`exam_eligibility_id`) USING BTREE,
  UNIQUE INDEX `user_id`(`user_id` ASC, `year_type_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 135 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '考试资格表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for t_institute_class
-- ----------------------------
DROP TABLE IF EXISTS `t_institute_class`;
CREATE TABLE `t_institute_class`  (
  `user_id` bigint NOT NULL COMMENT '学院人员的id',
  `college_class_id` bigint NOT NULL COMMENT '学院的id',
  PRIMARY KEY (`user_id`, `college_class_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '学院人和学院的关系表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for t_question_bank
-- ----------------------------
DROP TABLE IF EXISTS `t_question_bank`;
CREATE TABLE `t_question_bank`  (
  `question_bank_id` bigint NOT NULL AUTO_INCREMENT COMMENT '题库id',
  `question_type` bigint NOT NULL COMMENT '题目类型: 示例1.单选题 2.多选题 3.判断题',
  `correct` json NOT NULL COMMENT '正确答案 示例, 0表示A , 1表示B , 2表示C ,  3表示D, 判断题,  0表示对, 1表示错, 存储格式,:单选题[1], 多选题[0, 2, 3], 判断题[0]',
  `text_context` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '题目内容',
  `arr_options` json NULL COMMENT '题目选项, 使用数组存储题目选项 [\"A.选项1\", \"B.选项2\",\"C.选项3\", \"D.选项4\"],如果是判断题不需要这个',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `create_by` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人的用户id',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间有数据修改会自动更新',
  `update_by` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '更新人的用户id',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  PRIMARY KEY (`question_bank_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 574 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '题库表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for t_student_class
-- ----------------------------
DROP TABLE IF EXISTS `t_student_class`;
CREATE TABLE `t_student_class`  (
  `user_id` bigint NOT NULL COMMENT '学生的id',
  `college_class_id` bigint NOT NULL COMMENT '班级的id',
  PRIMARY KEY (`user_id`, `college_class_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '学生和班级的关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for t_teacher_class
-- ----------------------------
DROP TABLE IF EXISTS `t_teacher_class`;
CREATE TABLE `t_teacher_class`  (
  `user_id` bigint NOT NULL COMMENT '老师的id',
  `college_class_id` bigint NOT NULL COMMENT '班级的id',
  PRIMARY KEY (`user_id`, `college_class_id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '老师和班级的关联表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for t_test_paper
-- ----------------------------
DROP TABLE IF EXISTS `t_test_paper`;
CREATE TABLE `t_test_paper`  (
  `test_paper_id` bigint NOT NULL AUTO_INCREMENT COMMENT '试卷表的id',
  `year_type_id` bigint NOT NULL COMMENT '年度',
  `user_id` bigint NOT NULL COMMENT '学生的id',
  `nick_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '用户姓名,学生姓名或者教师姓名',
  `user_name` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '用户账号, (学生就学号, 老师就是工号)',
  `answer_sheet_ids` json NULL COMMENT '答题卡的id 示例:[111, 222, 33]',
  `total_points` decimal(10, 2) NULL DEFAULT NULL COMMENT '学生的考试分数,没有数据说明没有提交, 定时任务来刷新',
  `type_nums` json NOT NULL COMMENT '考试每个题型出题数量 示例:[{\"1\":15}, {\"2\":5}, {\"3\":10}]',
  `setting_total_points` bigint NOT NULL COMMENT '这次考试设置试卷总分数, 例如100',
  `pass_total` bigint NOT NULL COMMENT '这次考试的合格线, 百分制, 90等于 占总分90%以上(包含90%)合格',
  `config` json NOT NULL COMMENT '每个题型占总分的百分百比, 示例     [{\"1\":40}, {\"2\":50}, {\"3\":10}]',
  `is_pass` bigint NOT NULL DEFAULT -1 COMMENT '是否合格, 1表示合格 0表示不合格 , -1表示未提交结算',
  `begin_time` datetime NOT NULL COMMENT '考试开始时间',
  `end_time` datetime NOT NULL COMMENT '考试结束时间, 提交试卷相差5秒也可以提交, 预防网络',
  `end_submit_time` datetime NULL DEFAULT NULL COMMENT '最后提交试卷的时间',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `create_by` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人的用户id',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间有数据修改会自动更新',
  `update_by` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人的用户id',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  PRIMARY KEY (`test_paper_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 119 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '试卷表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Table structure for t_year_type
-- ----------------------------
DROP TABLE IF EXISTS `t_year_type`;
CREATE TABLE `t_year_type`  (
  `year_type_id` bigint NOT NULL AUTO_INCREMENT COMMENT '年度表的id',
  `year_type_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '年度表的名字',
  `begin_time` datetime NOT NULL COMMENT '开始考试时间',
  `end_time` datetime NOT NULL COMMENT '结束考试时间',
  `remark` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '备注',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `create_by` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '创建人的用户id',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间有数据修改会自动更新',
  `update_by` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '更新人的id',
  `del_flag` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
  PRIMARY KEY (`year_type_id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 34 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '年度表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- View structure for v_annu_prize
-- ----------------------------
DROP VIEW IF EXISTS `v_annu_prize`;
CREATE ALGORITHM = UNDEFINED SQL SECURITY DEFINER VIEW `v_annu_prize` AS select `a`.`annu_prize_apply_id` AS `annu_prize_apply_id`,`a`.`annu_prize_id` AS `annu_prize_id`,`a`.`studnet_user_id` AS `studnet_user_id`,`a`.`college_class_id` AS `college_class_id`,`a`.`major_id` AS `major_id`,`a`.`english_level_four` AS `english_level_four`,`a`.`is_update_grade` AS `is_update_grade`,`a`.`update_remark` AS `update_remark`,`a`.`material` AS `material`,`a`.`level_url` AS `level_url`,`a`.`status` AS `status`,`a`.`moral_education_points` AS `moral_education_points`,`a`.`is_fail` AS `is_fail`,`a`.`is_disciplinary` AS `is_disciplinary`,`a`.`disciplinary` AS `disciplinary`,`a`.`physical_test_scores` AS `physical_test_scores`,`a`.`credit_credits` AS `credit_credits`,`a`.`total_points` AS `total_points`,`a`.`average_english_score` AS `average_english_score`,`a`.`create_by` AS `create_by`,`a`.`create_time` AS `create_time`,`a`.`update_by` AS `update_by`,`a`.`update_time` AS `update_time`,`a`.`del_flag` AS `del_flag`,`a`.`remark` AS `remark`,(case when (cast(`a`.`status` as signed) > 2) then `r`.`credit_rank` else NULL end) AS `credit_rank` from (`q_annu_prize_apply` `a` left join (select `q_annu_prize_apply`.`annu_prize_apply_id` AS `annu_prize_apply_id`,row_number() OVER (PARTITION BY `q_annu_prize_apply`.`annu_prize_id`,`q_annu_prize_apply`.`major_id` ORDER BY (case when ((cast(`q_annu_prize_apply`.`english_level_four` as decimal(10,2)) >= 350) or (cast(`q_annu_prize_apply`.`average_english_score` as decimal(10,2)) >= 70)) then 0 else 1 end),cast(`q_annu_prize_apply`.`credit_credits` as decimal(10,2)) desc,`q_annu_prize_apply`.`annu_prize_apply_id` )  AS `credit_rank` from `q_annu_prize_apply` where (cast(`q_annu_prize_apply`.`status` as signed) > 2)) `r` on((`a`.`annu_prize_apply_id` = `r`.`annu_prize_apply_id`)));

-- ----------------------------
-- View structure for v_annu_prize_apply
-- ----------------------------
DROP VIEW IF EXISTS `v_annu_prize_apply`;
CREATE ALGORITHM = UNDEFINED SQL SECURITY DEFINER VIEW `v_annu_prize_apply` AS select `a`.`annu_prize_apply_id` AS `annu_prize_apply_id`,`a`.`annu_prize_id` AS `annu_prize_id`,`a`.`studnet_user_id` AS `studnet_user_id`,`a`.`college_class_id` AS `college_class_id`,`a`.`major_id` AS `major_id`,`a`.`english_level_four` AS `english_level_four`,`a`.`is_update_grade` AS `is_update_grade`,`a`.`update_remark` AS `update_remark`,`a`.`material` AS `material`,`a`.`level_url` AS `level_url`,`a`.`status` AS `status`,`a`.`moral_education_points` AS `moral_education_points`,`a`.`is_fail` AS `is_fail`,`a`.`is_disciplinary` AS `is_disciplinary`,`a`.`disciplinary` AS `disciplinary`,`a`.`physical_test_scores` AS `physical_test_scores`,`a`.`credit_credits` AS `credit_credits`,`a`.`total_points` AS `total_points`,`a`.`average_english_score` AS `average_english_score`,`a`.`create_by` AS `create_by`,`a`.`create_time` AS `create_time`,`a`.`update_by` AS `update_by`,`a`.`update_time` AS `update_time`,`a`.`del_flag` AS `del_flag`,`a`.`remark` AS `remark`,`r`.`credit_rank` AS `credit_rank` from (`q_annu_prize_apply` `a` left join (select `q_annu_prize_apply`.`annu_prize_apply_id` AS `annu_prize_apply_id`,row_number() OVER (PARTITION BY `q_annu_prize_apply`.`annu_prize_id`,`q_annu_prize_apply`.`major_id` ORDER BY (case when ((cast(`q_annu_prize_apply`.`english_level_four` as decimal(10,2)) > 350) or (cast(`q_annu_prize_apply`.`average_english_score` as decimal(10,2)) >= 70)) then 0 else 1 end),cast(`q_annu_prize_apply`.`credit_credits` as decimal(10,2)) desc )  AS `credit_rank` from `q_annu_prize_apply` where (cast(`q_annu_prize_apply`.`status` as signed) > 2)) `r` on((`a`.`annu_prize_apply_id` = `r`.`annu_prize_apply_id`)));

-- ----------------------------
-- View structure for v_annu_prize_apply_rank
-- ----------------------------
DROP VIEW IF EXISTS `v_annu_prize_apply_rank`;
CREATE ALGORITHM = UNDEFINED SQL SECURITY DEFINER VIEW `v_annu_prize_apply_rank` AS select `a`.`annu_prize_apply_id` AS `annu_prize_apply_id`,`a`.`annu_prize_id` AS `annu_prize_id`,`a`.`studnet_user_id` AS `studnet_user_id`,`a`.`college_class_id` AS `college_class_id`,`a`.`major_id` AS `major_id`,`a`.`english_level_four` AS `english_level_four`,`a`.`is_update_grade` AS `is_update_grade`,`a`.`update_remark` AS `update_remark`,`a`.`material` AS `material`,`a`.`level_url` AS `level_url`,`a`.`status` AS `status`,`a`.`moral_education_points` AS `moral_education_points`,`a`.`is_fail` AS `is_fail`,`a`.`is_disciplinary` AS `is_disciplinary`,`a`.`disciplinary` AS `disciplinary`,`a`.`physical_test_scores` AS `physical_test_scores`,`a`.`credit_credits` AS `credit_credits`,`a`.`total_points` AS `total_points`,`a`.`average_english_score` AS `average_english_score`,`a`.`create_by` AS `create_by`,`a`.`create_time` AS `create_time`,`a`.`update_by` AS `update_by`,`a`.`update_time` AS `update_time`,`a`.`del_flag` AS `del_flag`,`a`.`remark` AS `remark`,(case when (cast(`a`.`status` as signed) > 2) then `r`.`credit_rank` else NULL end) AS `credit_rank` from (`q_annu_prize_apply` `a` left join (select `q_annu_prize_apply`.`annu_prize_apply_id` AS `annu_prize_apply_id`,row_number() OVER (PARTITION BY `q_annu_prize_apply`.`annu_prize_id`,`q_annu_prize_apply`.`major_id` ORDER BY (case when ((cast(`q_annu_prize_apply`.`english_level_four` as decimal(10,2)) >= 350) or (cast(`q_annu_prize_apply`.`average_english_score` as decimal(10,2)) >= 70)) then 0 else 1 end),cast(`q_annu_prize_apply`.`credit_credits` as decimal(10,2)) desc,`q_annu_prize_apply`.`annu_prize_apply_id` )  AS `credit_rank` from `q_annu_prize_apply` where (cast(`q_annu_prize_apply`.`status` as signed) > 2)) `r` on((`a`.`annu_prize_apply_id` = `r`.`annu_prize_apply_id`)));

SET FOREIGN_KEY_CHECKS = 1;
```



## Nacos的配置信息

### 主要页面的热更新的配置信息

文件:cms-exam-quA.yml

```yaml
# Tomcat ,nacos拉取失败的默认配置端口
server:
  port: 10668

stuent:
  paper:
    # 考试时间时长, 90分钟
    duration: 90
    # 每个题型 选出多少题 key(题型): vluae(数量) , PS这些题型来自字典
    typeNums:
      # 1代表选择题: 15表示考试出现15道选择题
      1: 1
      # 2代表多选题: 5表示考试出现5道多选题
      2: 1
      # 3代表判断题: 10表示出现10道选择题
      3: 1
    # 表示这次考试总分多少, 现在表示总分150
    totalPoints: 150
    # 考试是合格线, 百分制, 90表示分数到总分数的90%就合格
    passTotal: 90
    # 每个题型 分数占比为多少 key(题型): vlaue(分数占比) PS: 1.所有总和要为100  2.数量一定要和Stuent.paper.typeNums 类型数量一致
    config:
      # 1代表选择题: 占总分的30%
      1: 40
      # 2代表多选题: 占总分的50%
      2: 50
      # 3代表判断题 占总分10%
      3: 10
    # 上面的配置发生错误就会启动下面这个默认配置	(默认配置不要乱改),例如:题型数量变少,或者总分不到100%,都会使用默认配置
  # paperDefault:
  #   # 考试时间时长, 90分钟
  #   duration: 90
  #   # 每个题型 选出多少题 key(题型): vluae(数量) , PS这些题型来自字典
  #   typeNums:
  #     # 1代表选择题: 15表示考试出现15道选择题
  #     1: 15
  #     # 2代表多选题: 5表示考试出现5道多选题
  #     2: 5
  #     # 3代表判断题: 10表示出现10道选择题
  #     3: 10
  #   # 表示这次考试总分多少, 现在表示总分150
  #   totalPoints: 150
  #   # 考试是合格线, 百分制, 90表示分数到总分数的90%就合格
  #   passTotal: 90
  #   # 每个题型 分数占比为多少 key(题型): vlaue(分数占比) PS: 1.所有总和要为100  2.数量一定要和Stuent.paper.typeNums 类型数量一致
  #   config:
  #     # 1代表选择题: 占总分的30%
  #     1: 40
  #     # 2代表多选题: 占总分的50%
  #     2: 50
  #     # 3代表判断题 占总分10%
  #     3: 10

# 只下面这里可以写百分号上面都不可以写百分号
scholarship:
  config:
    # 学院的获奖人数为在校生总人数的 20%
    collegeTotal: "20%"
    # 同年级同专业在校生总人数的 20%
    total: "20%"
    # 特等奖不超过同年级同专业学生获奖人数的 2%
    topGrade: "2%"
    # 一等奖不超过同年级同专业学生获奖人数的 6%，
    firstPrize: "6%"
    # 二等奖不超过同年级同专业学生获奖人数的 15%，
    accessit: "15%"
    # 德育分合格线 合格线 85分
    moralEducationPoints: "85"
    # 体测 合格线 60
    physicalTestScores: "60"
```

### 全部配置信息

applicationExam-quA.yml

```yaml
spring:
  autoconfigure:
    exclude: com.alibaba.druid.spring.boot.autoconfigure.DruidDataSourceAutoConfigure
  mvc:
    pathmatch:
      matching-strategy: ant_path_matcher
  # 不序列化空的数据
  jackson:
    default-property-inclusion: non_null
  redis:
    host: 172.17.0.5
    port: 6379
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://172.17.0.4:3306/cms-plus?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8
    username: root
    password: 123456


mybatis-plus:
  mapper-locations: classpath*:mapper/*.xml
  configuration:
    map-underscore-to-camel-case: true # 开启驼峰命名转换
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl # SQL 日志输出到控制台
  global-config:
    db-config:
      id-type: auto # 主键策略
      logic-delete-field: delFlag # 逻辑删除字段名
      logic-not-delete-value: 0 # 逻辑未删除值
      logic-delete-value: 1 # 逻辑删除值    
```

application-quA.yml

```yaml
spring:
  autoconfigure:
    exclude: com.alibaba.druid.spring.boot.autoconfigure.DruidDataSourceAutoConfigure
  servlet:
    multipart:
      max-file-size: 5MB
      max-request-size: 5MB
  mvc:
    pathmatch:
      matching-strategy: ant_path_matcher
  # 不序列化空的数据
  jackson:
    default-property-inclusion: non_null

mybatis-plus:
  mapper-locations: classpath*:mapper/**/*.xml
  configuration:
    # 控制台打印完整带参数SQL语句
    log-impl: org.apache.ibatis.logging.stdout.StdOutImpl
  global-config:
    db-config:
      logic-delete-field: del_flag # 约定全局删除字段
      logic-delete-value: 1 # 表示被标记为删除的数据
      logic-not-delete-value: 0 # 表示未被标记为删除的数据
```

cms-auth-quA.yml

```yaml
# Tomcat
server:
  port: 10241

# Spring
spring:
  redis:
    host: 172.17.0.5
    port: 6379
```

cms-exam-quA.yml

```yaml
# Tomcat ,nacos拉取失败的默认配置端口
server:
  port: 10668

stuent:
  paper:
    # 考试时间时长, 90分钟
    duration: 90
    # 每个题型 选出多少题 key(题型): vluae(数量) , PS这些题型来自字典
    typeNums:
      # 1代表选择题: 15表示考试出现15道选择题
      1: 1
      # 2代表多选题: 5表示考试出现5道多选题
      2: 1
      # 3代表判断题: 10表示出现10道选择题
      3: 1
    # 表示这次考试总分多少, 现在表示总分150
    totalPoints: 150
    # 考试是合格线, 百分制, 90表示分数到总分数的90%就合格
    passTotal: 90
    # 每个题型 分数占比为多少 key(题型): vlaue(分数占比) PS: 1.所有总和要为100  2.数量一定要和Stuent.paper.typeNums 类型数量一致
    config:
      # 1代表选择题: 占总分的30%
      1: 40
      # 2代表多选题: 占总分的50%
      2: 50
      # 3代表判断题 占总分10%
      3: 10
    # 上面的配置发生错误就会启动下面这个默认配置	(默认配置不要乱改),例如:题型数量变少,或者总分不到100%,都会使用默认配置
  # paperDefault:
  #   # 考试时间时长, 90分钟
  #   duration: 90
  #   # 每个题型 选出多少题 key(题型): vluae(数量) , PS这些题型来自字典
  #   typeNums:
  #     # 1代表选择题: 15表示考试出现15道选择题
  #     1: 15
  #     # 2代表多选题: 5表示考试出现5道多选题
  #     2: 5
  #     # 3代表判断题: 10表示出现10道选择题
  #     3: 10
  #   # 表示这次考试总分多少, 现在表示总分150
  #   totalPoints: 150
  #   # 考试是合格线, 百分制, 90表示分数到总分数的90%就合格
  #   passTotal: 90
  #   # 每个题型 分数占比为多少 key(题型): vlaue(分数占比) PS: 1.所有总和要为100  2.数量一定要和Stuent.paper.typeNums 类型数量一致
  #   config:
  #     # 1代表选择题: 占总分的30%
  #     1: 40
  #     # 2代表多选题: 占总分的50%
  #     2: 50
  #     # 3代表判断题 占总分10%
  #     3: 10

# 只下面这里可以写百分号上面都不可以写百分号
scholarship:
  config:
    # 学院的获奖人数为在校生总人数的 20%
    collegeTotal: "20%"
    # 同年级同专业在校生总人数的 20%
    total: "20%"
    # 特等奖不超过同年级同专业学生获奖人数的 2%
    topGrade: "2%"
    # 一等奖不超过同年级同专业学生获奖人数的 6%，
    firstPrize: "6%"
    # 二等奖不超过同年级同专业学生获奖人数的 15%，
    accessit: "15%"
    # 德育分合格线 合格线 85分
    moralEducationPoints: "85"
    # 体测 合格线 60
    physicalTestScores: "60"
  
```

cms-file-quA.yml

```yaml
# Minio配置
minio:
  url: http://172.17.0.6:9001
  accessKey: admin
  secretKey: kaoshi@admin123
  fileBucketName: cms-file
  
spring:
  redis:
    host: 172.17.0.5
    port: 6379
```

cms-gateway-quA.yml

```yaml
# Tomcat
server:
  port: 8081

# Spring
spring:
  redis:
    host: 172.17.0.5
    port: 6379
  cloud:
    gateway:
      discovery:
        locator:
          lowerCaseServiceId: true
          enabled: true
      routes:
          # 路由id，自定义，只要唯一即可
        - id: cms-system
          # 路由的目标地址 lb就是负载均衡，后面跟服务名称
          uri: lb://cms-system
          # 路由断言，也就是判断请求是否符合路由规则的条件
          predicates:
            - Path=/system/**
          # 匹配过滤器
          filters:
            - StripPrefix=1
          # 配置额外信息
          metadata:
            swaggerName: "系统管理服务"
    # 新增的 cms-exam 路由
        - id: cms-exam
          uri: lb://cms-exam
          predicates:
            - Path=/exam/**
          filters:
            - StripPrefix=1
          metadata:
            swaggerName: "学生手册考试服务"

          # 路由id，自定义，只要唯一即可
        - id: cms-file
          # 路由的目标地址 lb就是负载均衡，后面跟服务名称
          uri: lb://cms-file
          # 路由断言，也就是判断请求是否符合路由规则的条件
          predicates:
            - Path=/file/**
          # 匹配过滤器
          filters:
            - StripPrefix=1
          # 配置额外信息
          metadata:
            swaggerName: "系统文件管理服务"
        - id: cms-auth
          uri: lb://cms-auth
          predicates:
            - Path=/auth/**
          filters:
            - CacheRequestFilter
            - StripPrefix=1
security:
  # 不校验白名单
  ignore:
    whites:
      - /auth/logout
      - /auth/login
      - /auth/register
      - /*/v2/api-docs
```

cms-system-quA.yml

```yaml
# Tomcat
server:
  port: 10240

spring:
  redis:
    host: 172.17.0.5
    port: 6379
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://172.17.0.4:3306/cms-plus?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8
    # url: jdbc:mysql://182.91.30.200:3306/cms-plus?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=true&serverTimezone=GMT%2B8
    username: root
    password: 123456
```

# 开发环境需要用的中间件

全部中间件部署到云服务器,为防止中间件暴露被攻击,使用到openvpn进行搭建内网,为保存环境一致性使用到使用到docker进行部署中间件,还有一些网络执行进行转发把网络进行连通,openvpn搭建的网段是A类,docker的网段是b类

## 使用其他中间件的搭建命令

```bash
# 使用docker部署,我都习惯把中间件的文件进行映射到/mydata/***
# 当中我会知道docker镜像或者没有,特别nacos要注意,同样版本,使用镜像源不一样,会出现就是连接不是配置文件,这个时候就可以考虑换一下镜像源

# 1.MySql的部署
docker run \
-d \
--name mysql \
-p 3307:3306 \
--restart unless-stopped \
-e MYSQL_ROOT_PASSWORD=kaoshi668@java \
docker.xuanyuan.me/mysql:8.0.20

# 2.Redis部署
docker run -d \
  --name redis \
  -p 6378:6379 \
  --restart unless-stopped \
  -v /mydata/redisA/data:/data \
  -v /mydata/redisA/conf/redis.config:/etc/redis/redis.conf  \
  redis:6.2.6
# 修改 Redis 容器密码的方法,进入容器
docker exec -it redis bash
# 登录 Redis
redis-cli
# 如果当前 Redis 已设置密码，则需要先进行认证：
AUTH current-secret-pw
# 登录成功后，使用 Redis 命令修改密码：
CONFIG SET requirepass "redis@kaoshi668java"
# 之后就重启容器,进行连接redis进行测试是否修改成功


# 3.minio的部署
# MinIO 从 2025 年 5 月 24 日之后的版本开始简化控制台，
# 区级的minio
# 下载镜像
docker pull minio/minio:latest --variant=server-zh
# 创建文件
mkdir /var/mydata/minio/data
mkdir /var/mydata/minio/conf
# 运行容器
docker run -d --restart=always \
--name minio \
-p 9000:9000 \
-p 9001:9001 \
-e "MINIO_ROOT_USER=admin" \
-e "MINIO_ROOT_PASSWORD=kaoshi@admin123" \
-v /mydata/minio/data:/data \
-v /mydata/minio/conf:/root/.minio \
minio/minio:latest \
server /data --console-address ":9000" --address ":9001"
```

## nacos部署

```bash
# 版本:nacos2.4.3
docker pull nacos/nacos-server:latest
# 1.1准备mysql数据库


# 1.2 准备custom.env文件的内容
# 内容如下：
PREFER_HOST_MODE=hostname
MODE=standalone
SPRING_DATASOURCE_PLATFORM=mysql
# 这里改成数据库的连接地址，也就是你虚拟机的地址
MYSQL_SERVICE_HOST=你mysql的ip
MYSQL_SERVICE_DB_NAME=存储nacos的数据库名
MYSQL_SERVICE_PORT=3306
MYSQL_SERVICE_USER=root
MYSQL_SERVICE_PASSWORD=root
MYSQL_SERVICE_DB_PARAM=characterEncoding=utf8&connectTimeout=1000&socketTimeout=3000&autoReconnect=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai
# 4个参数转下去可以设置密码
-e NACOS_AUTH_ENABLE=true \
-e NACOS_AUTH_TOKEN=e3VzZXI6eWF3dSx0YWc6YWRtaW4sc2V4Om5hbixhZGRyOmNvbS54ay5tcmx9 \
-e NACOS_AUTH_IDENTITY_KEY=nacos \
-e NACOS_AUTH_IDENTITY_VALUE=serve \


#第二步 
docker run -d \
--name nacos \
--env-file /mydata/nacos/custom.env \
-e NACOS_AUTH_ENABLE=true \
-e NACOS_AUTH_TOKEN=e3VzZXI6eWF3dSx0YWc6YWRtaW4sc2V4Om5hbixhZGRyOmNvbS54ay5tcmx9 \
-e NACOS_AUTH_IDENTITY_KEY=nacos@qqq1 \
-e NACOS_AUTH_IDENTITY_VALUE=serve@asda \
-p 8848:8848 \
-p 9848:9848 \
-p 9849:9849 \
--restart always \
nacos/nacos-server:latest


```



