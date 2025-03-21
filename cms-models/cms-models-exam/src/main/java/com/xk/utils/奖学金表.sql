-- 删除旧表 (存在则删除)
DROP TABLE IF EXISTS `t_college_class`;
DROP TABLE IF EXISTS `t_student_class`;
DROP TABLE IF EXISTS `t_teacher_class`;
DROP TABLE IF EXISTS `t_institute_class`;
DROP TABLE IF EXISTS `q_annu_head_count`;
DROP TABLE IF EXISTS `q_annu_prize`;
DROP TABLE IF EXISTS `q_annu_prize_apply`;
DROP TABLE IF EXISTS `q_scores`;
DROP TABLE IF EXISTS `q_not_credit_credits`;


-- 给用户表设置4级最高分数
-- 查看对应同年级同专业的 排名实时计算,不进行存储
CREATE TABLE `t_college_class` (
    `college_class_id` bigint NOT NULL AUTO_INCREMENT COMMENT '班级表的id(新名字:节点ID)',
    `parent_id` bigint DEFAULT NULL COMMENT '父节点ID',
    `type` char(1)  NOT NULL DEFAULT 'C' COMMENT '节点类型( C表示:学院   Y表示:年级 M表示:专业 G表示:班级)',
    `college_name` varchar(255)  NOT NULL COMMENT '班级的名称, (新名称:节点名称)',
    `create_by` varchar(64)  DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT NULL COMMENT '创建时间',
    `update_by` varchar(64)  DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT NULL COMMENT '更新时间',
    `del_flag` char(1)  DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
    `g_college_name` varchar(255) GENERATED ALWAYS AS (if((`type` = 'G'),`college_name`,NULL)) VIRTUAL COMMENT '虚拟列：仅当type=G（班级）时存储college_name',
    -- 主键与索引的注释
    PRIMARY KEY (`college_class_id`) USING BTREE COMMENT '主键：节点唯一标识',
    -- 唯一性约束
    UNIQUE KEY `unique_node` (`parent_id`,`college_name`) COMMENT '唯一约束：同一父节点下不允许重复的子节点名称',
    UNIQUE KEY `idx_unique_g_college` (`g_college_name`) COMMENT '唯一约束：班级节点（type=G）名称全局唯一',
    --  '外键约束：parent_id必须引用已存在的节点ID（确保父子关系有效性）'
    CONSTRAINT `fk_parent`
    FOREIGN KEY (`parent_id`)
    REFERENCES `t_college_class` (`college_class_id`)
) ENGINE=InnoDB AUTO_INCREMENT=20 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='班级表(新名字:学校层结构级表)';


CREATE TABLE `t_student_class` (
    `user_id` bigint NOT NULL COMMENT '学生的id',
    `college_class_id` bigint NOT NULL COMMENT '班级的id',
    PRIMARY KEY (`user_id`,`college_class_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='学生和班级的关联表';


CREATE TABLE `t_teacher_class` (
    `user_id` bigint NOT NULL COMMENT '老师的id',
    `college_class_id` bigint NOT NULL COMMENT '班级的id',
    PRIMARY KEY (`user_id`,`college_class_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='老师和班级的关联表';


CREATE TABLE `t_institute_class`(
    `user_id` bigint NOT NULL COMMENT '学院人员的id',
    `college_class_id` bigint NOT NULL COMMENT '学院的id',
    PRIMARY KEY (`user_id`,`college_class_id`) USING BTREE
)ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='学院人和学院的关系表';

CREATE TABLE `q_annu_head_count`(
    `annu_head_count_id`  bigint NOT NULL AUTO_INCREMENT COMMENT'年度人数id',
    `count_type` char(1)  NOT NULL DEFAULT 'C' COMMENT '类型 C表示:学院  M表示:专业(同年级同专业)',
    `college_class_id` bigint NOT NULL COMMENT '关联结构表的id(设置学院或者同专业同年级的id 就学院id 或者 专业id)',
    `annu_prize_id` bigint NOT NULL COMMENT '评奖年度表的id',
    `total` varchar(255) DEFAULT '0' NOT NULL COMMENT '总人数(包含子节点)',
    `winning_total` varchar(255) DEFAULT '0' NOT NULL COMMENT '获奖总人数(人工设定名额) ps:学院类型这个值无效  一开始年级的 人工名额 = 计算名额,因为年级会四合五入 , 年级人工和超出学院的总人数就不可以 评奖,                              ',
    `count_winning_total` varchar(255) DEFAULT '0' NOT NULL COMMENT '获奖总人数(系统自动计算,学院计算只会计算舍) 学院的子节点 所有人工设定名额和 超出这个值就无法进行人数评奖',
    `use_winning_total` varchar(255) DEFAULT '0' NOT NULL COMMENT '总获奖人数使用数量(已使用名额)  ',
    `grand_prize` varchar(255) DEFAULT '0' NOT NULL COMMENT '特等奖人数(只计算名额数量)',
    `first_prize` varchar(255) DEFAULT '0' NOT NULL COMMENT '一等奖人数(只计算名额数量)',
    `second_prize` varchar(255) DEFAULT '0' NOT NULL COMMENT '二等奖人数(只计算名额数量)',
    `third_prize` varchar(255) DEFAULT '0' NOT NULL COMMENT '三等奖人数(只计算名额数量)',
    `create_time` datetime DEFAULT NULL COMMENT '创建时间',
    `update_by` varchar(64)  DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT NULL COMMENT '更新时间',
    `del_flag` char(1)  DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
    PRIMARY KEY (`annu_head_count_id`) USING BTREE
)ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='年度人数表';


CREATE TABLE `q_annu_prize_apply` (
     `annu_prize_apply_id` bigint NOT NULL AUTO_INCREMENT COMMENT '奖学金申请表id',
     `annu_prize_id` bigint NOT NULL COMMENT '评奖年度id',
     `studnet_user_id` bigint NOT NULL COMMENT '学生表的id',
     `teacher_user_id` bigint NOT NULL COMMENT '老师表的id',
     `college_class_id` bigint NOT NULL COMMENT '班级表的id',
     `major_id` bigint NOT NULL COMMENT '专业的id',
     `english_level_four` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '4级分数(从用户表当中cv),修改时候同时修改用户表的4级成绩',
     `is_update_grade` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '1' COMMENT '是否申请修改成绩(在奖学金的未申请和已申请状态进行修改) 0:申请失败(可以重复申请) 1:表示: 没有申请  2:有申请   3:申请成功',
     `update_remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '' COMMENT '修改备注(老师对学生的申请修改的备注)',
     `material` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci COMMENT '修改成绩材料说明',
     `level_url` json NOT NULL COMMENT '成绩修改材料证明 URL存储示例: ["URL1","URL2"]',
     `status` char(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '1' COMMENT '项目状态(基础条件符合才可以申请否则不可以申请)       ' ||
         ' 0:驳回(根据条件系统自动判断,不合格直接驳回,老师也可以手动添加为通过) 1:未申请 2:已申请(没有问题申请)  3:通过(也可以手动剔除为驳回) 4:学院审核 5:学校审核 6.申请成功',
     `moral_education_points` varchar(64) NOT NULL DEFAULT '0' COMMENT '德育分 nacos设置85',
     `is_fail` char(1) NOT NULL DEFAULT 'N' COMMENT '是否挂科 N无挂科 Y有挂科 (无挂科/缓考(个人原因)/旷考/补考/取消),根据导入分数进行判断,有就直接写为Y,或者手动加入成绩',
     `disciplinary` text COMMENT '违纪情况,只要有违纪记录,存在不可以评奖',
     `physical_test_scores` varchar(64) NOT NULL DEFAULT '0' COMMENT '体测成绩 (只能导入一次) nacos设置60',
     `credit_credits` varchar(64) NOT NULL DEFAULT '0' COMMENT '学分积(成绩变化一次计算一次)',
     `average_english_score` varchar(64) NOT NULL DEFAULT '0' COMMENT '平均英语成绩 nacos设置70',
     `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
     `create_time` datetime DEFAULT NULL COMMENT '创建时间',
     `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
     `update_time` datetime DEFAULT NULL COMMENT '更新时间',
     `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
     PRIMARY KEY (`annu_prize_apply_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='奖学金申请表';


-- 评奖年度表 有开始时间和结束时间 创建一个年度表,根据nacos配置信息进行计算 所有学院和不同年级不同专业的人数 获奖人数,
CREATE TABLE `q_annu_prize`(
    `annu_prize_id`  bigint NOT NULL AUTO_INCREMENT COMMENT'评奖年度id',
    `annu_prize_name` varchar(255) NOT NULL COMMENT '评奖年度名称',
    `start_time` datetime NOT NULL COMMENT '开始时间',
    `end_time` datetime NOT NULL COMMENT '结束时间',
    `year_type_id` bigint NOT NULL COMMENT '关联学生手册的年度id',
    `grade_level_required` json  NOT NULL COMMENT '需要年级[2022级,2021级,2020级] 因为评奖只有 会 大一到大四才会,只能有3个年级才可以进行,返回列表最新创建年级列表',
    `create_by` varchar(64)  DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT NULL COMMENT '创建时间',
    `update_by` varchar(64)  DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT NULL COMMENT '更新时间',
    `del_flag` char(1)  DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
    PRIMARY KEY (`annu_prize_id`) USING BTREE
)ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='评奖年度表';


-- 奖学金申请表,根据评奖年度表导入申请表(用户表存在当前最高英语4级成绩),再创建年度表时候就会生成申请表
-- 排名实时计算 ,写一个工具类实时计算排名
-- 4级 分数nacos设置350
-- 选择对应年度人数展示 还有一个参数,对应年度选择哪些年级(需要返回申请列表的年度列表)
CREATE TABLE `q_annu_prize_apply` (
    `annu_prize_apply_id` bigint NOT NULL AUTO_INCREMENT COMMENT '奖学金申请表id',
    `annu_prize_id` bigint NOT NULL COMMENT '评奖年度id',
    `studnet_user_id` bigint NOT NULL COMMENT '学生表的id',
    `teacher_user_id` bigint NOT NULL COMMENT '老师表的id',
    `college_class_id` bigint NOT NULL COMMENT '班级表的id',
    `major_id` bigint NOT NULL COMMENT '专业的id',
    `english_level_four` varchar(255)  NOT NULL COMMENT '4级分数(从用户表当中cv),修改时候同时修改用户表的4级成绩',
    `is_update_grade` char(1)  NOT NULL DEFAULT '1' COMMENT '是否申请修改成绩 0:申请失败(可以重复申请) 1:表示: 没有申请  2:有申请   3:申请成功',
    `update_remark` varchar(255)  NOT NULL DEFAULT '' COMMENT '修改备注(老师对学生的申请修改的备注)',
    `material` text  COMMENT '修改成绩材料说明',
    `level_url` json NOT NULL COMMENT '成绩修改材料证明 URL存储示例: ["URL1","URL2"]',
    `status` char(10)  NOT NULL DEFAULT '1' COMMENT '0:驳回(根据条件系统自动判断,不合格直接驳回,老师也可以手动添加为通过) 1:未申请 2:已申请(没有问题申请)  3:通过(也可以手动剔除为驳回) 4:学院审核 5:学校审核 6.申请成功',
    `moral_education_points` varchar(64) NOT NULL DEFAULT '0' COMMENT '德育分 nacos设置85',
    `is_fail` char(1) NOT NULL DEFAULT 'N' COMMENT '是否挂科 N无挂科 Y有挂科 (无挂科/缓考(个人原因)/旷考/补考/取消),根据导入分数进行判断,有就直接写为Y,或者手动加入成绩',
    `disciplinary` text COMMENT '违纪情况,只要有违纪记录,存在不可以评奖',
    `physical_test_scores` varchar(64) NOT NULL DEFAULT '0' COMMENT '体测成绩 (只能导入一次) nacos设置60',
    `credit_credits` varchar(64) NOT NULL DEFAULT '0' COMMENT '学分积(成绩变化一次计算一次)',
    `average_english_score` varchar(64) NOT NULL DEFAULT '0' COMMENT '平均英语成绩 nacos设置70',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT NULL COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT NULL COMMENT '更新时间',
    `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
    PRIMARY KEY (`annu_prize_apply_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='奖学金申请表';

-- 成绩表
CREATE TABLE `q_scores`(
     `scores_id`  bigint NOT NULL AUTO_INCREMENT COMMENT'成绩表id',
     `annu_prize_apply_id` bigint NOT NULL COMMENT '奖学金申请表的id',
     `semester` varchar(255) NOT NULL COMMENT '学期',
     `lesson_program_number` varchar(255) NOT NULL COMMENT '课程编号',
     `course_name` varchar(255) NOT NULL COMMENT '课程名称',
     `scores` varchar(255) NOT NULL COMMENT '分数所有文字分数都默认为0,导入时候存在 不及格:45 及格:65 中:75 良:85 优:95 其他导入成绩全部为0分 并且给当前用户记录挂科',
     `credits` varchar(255) NOT NULL COMMENT '学分 ',
     `grade_category` varchar(255) NOT NULL COMMENT '成绩类别 只有<正考>参与计算 还存在重修',
     `is_credit_credits` char(1) DEFAULT 'N' NOT NULL  COMMENT '是否计算学分积 N代表:不计算,Y代表:计算',
     `create_by` varchar(64)  DEFAULT '' COMMENT '创建者',
     `create_time` datetime DEFAULT NULL COMMENT '创建时间',
     `update_by` varchar(64)  DEFAULT '' COMMENT '更新者',
     `update_time` datetime DEFAULT NULL COMMENT '更新时间',
     `del_flag` char(1)  DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
     PRIMARY KEY (`scores_id`) USING BTREE
)ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='成绩表';

-- 不参加计算学分积课程
CREATE TABLE `q_not_credit_credits`(
    `not_credit_credits_id`  bigint NOT NULL AUTO_INCREMENT COMMENT'不参与计算学分积课程id',
    `lesson_program_number` varchar(255) NOT NULL COMMENT '课程编号',
    `course_name` varchar(255) NOT NULL COMMENT '课程名称',
    `create_by` varchar(64)  DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT NULL COMMENT '创建时间',
    `update_by` varchar(64)  DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT NULL COMMENT '更新时间',
    `del_flag` char(1)  DEFAULT '0' COMMENT '删除标志（0代表存在 1代表删除）',
    PRIMARY KEY (`not_credit_credits_id`) USING BTREE
)ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='不参与计算学分积课程';


