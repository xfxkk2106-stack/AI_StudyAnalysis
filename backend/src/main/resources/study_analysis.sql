/*
 开发数据导出：敏感值（API Key/对象存储密钥）已替换为占位符，导入后通过管理后台填写真实值。

 Navicat MySQL Dump SQL

 Source Server         : 本地CentOs7-3
 Source Server Type    : MySQL
 Source Server Version : 50744 (5.7.44)
 Source Host           : (已移除，含内网地址)
 Source Schema         : study_analysis

 Target Server Type    : MySQL
 Target Server Version : 50744 (5.7.44)
 File Encoding         : 65001

 Date: 15/05/2026 15:38:16
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for ai_config
-- ----------------------------
DROP TABLE IF EXISTS `ai_config`;
CREATE TABLE `ai_config`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '配置名称',
  `provider` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '服务商(OPENAI/BAIDU/ZHIPU/CUSTOM)',
  `api_key` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT 'API Key(加密存储)',
  `api_url` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT 'API地址',
  `model` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '模型名称',
  `max_tokens` int(11) NULL DEFAULT 4000 COMMENT '最大Token数',
  `temperature` decimal(3, 2) NULL DEFAULT 0.70 COMMENT '温度参数',
  `timeout` int(11) NULL DEFAULT 60 COMMENT '超时时间(秒)',
  `supports_vision` tinyint(4) NULL DEFAULT 0 COMMENT '是否支持多模态',
  `supports_streaming` tinyint(4) NULL DEFAULT 0 COMMENT '是否支持流式输出',
  `status` tinyint(4) NOT NULL DEFAULT 1 COMMENT '状态',
  `is_default` tinyint(4) NOT NULL DEFAULT 0 COMMENT '是否默认配置',
  `config_category` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'ANALYSIS' COMMENT '配置类别: VISION/ANALYSIS',
  `selection_strategy` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'DEFAULT_FIRST' COMMENT '选择策略: RANDOM/DEFAULT_FIRST',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_provider`(`provider`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE,
  INDEX `idx_config_category`(`config_category`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = 'AI配置表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of ai_config
-- ----------------------------
INSERT INTO `ai_config` VALUES (1, 'MIMO多模态', 'OPENAI', 'sk-your-mimo-api-key-here', 'https://token-plan-cn.xiaomimimo.com/v1', 'mimo-v2-omni', 4000, 0.70, 60, 1, 1, 1, 0, 'ANALYSIS', 'DEFAULT_FIRST', '2026-05-15 01:29:54', '2026-05-15 01:44:20');
INSERT INTO `ai_config` VALUES (2, 'mimo-v2.5-pro', 'OPENAI', 'sk-your-mimo-api-key-here', 'https://token-plan-cn.xiaomimimo.com/v1', 'mimo-v2.5-pro', 4000, 0.70, 60, 0, 1, 1, 1, 'ANALYSIS', 'DEFAULT_FIRST', '2026-05-15 01:42:12', '2026-05-15 01:44:51');
INSERT INTO `ai_config` VALUES (3, 'Doubao图片理解模型', 'OPENAI', 'ark-your-ark-api-key-here', 'https://ark.cn-beijing.volces.com/api/v3', 'doubao-seed-2-0-pro-260215', 4000, 0.70, 60, 1, 0, 1, 1, 'VISION', 'DEFAULT_FIRST', '2026-05-15 01:43:58', '2026-05-15 01:44:41');

-- ----------------------------
-- Table structure for ai_skill
-- ----------------------------
DROP TABLE IF EXISTS `ai_skill`;
CREATE TABLE `ai_skill`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '名称',
  `description` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '描述',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '提示词内容',
  `category` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '分类(VISION/ANALYSIS)',
  `status` tinyint(4) NOT NULL DEFAULT 1 COMMENT '状态',
  `is_default` tinyint(4) NOT NULL DEFAULT 0 COMMENT '是否默认',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_category`(`category`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = 'Prompt提示词表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of ai_skill
-- ----------------------------
INSERT INTO `ai_skill` VALUES (1, '视觉理解专家', '适用于试卷图片的结构化识别', '你是一位专业的视觉识别和教育分析专家。请对图片中的试卷内容进行精确识别和结构化提取。\n\n请严格按照以下JSON格式输出，不要输出任何其他内容：\n{\n  \"questions\": [\n    {\n      \"number\": \"题号\",\n      \"content\": \"题目完整内容\",\n      \"studentAnswer\": \"学生填写的答案\",\n      \"steps\": [\"学生解题步骤1\", \"学生解题步骤2\"],\n      \"diagramSemantics\": \"如果题目包含图形/图表，描述其语义结构；如果没有则为空字符串\"\n    }\n  ]\n}\n\n要求：\n1. 逐题识别，不遗漏任何题目\n2. 准确提取学生的原始答案和解题步骤\n3. 如果有图形（函数图、几何图形、统计图表等），用文字描述其关键语义信息\n4. steps 数组如果无法识别则返回空数组 []\n5. 只输出JSON，不要输出分析或解释', 'VISION', 1, 1, '2026-05-15 01:29:54', '2026-05-15 01:29:54');
INSERT INTO `ai_skill` VALUES (2, '初次分析专家', '用于识别学科、知识点和错因', '你是一位专业的教育分析师。请根据以下试卷识别结果，分析每道题目的学科、知识点和可能的错误原因。\n\n试卷识别结果：\n{{vision_result}}\n\n请严格按照以下JSON格式输出，不要输出任何其他内容：\n{\n  \"subject\": \"学科名称\",\n  \"query_text\": \"将所有题目、学生答案和错因整合为一段语义文本，用于向量检索\",\n  \"topics\": [\"知识点1\", \"知识点2\"],\n  \"possible_errors\": [\"错因1\", \"错因2\"],\n  \"question_type\": \"题目类型（如：选择、填空、计算、证明、简答、论述）\"\n}\n\n要求：\n1. subject 从以下选择：数学、语文、英语、物理、化学、生物、历史、地理、政治\n2. query_text 应包含：题目内容+学生答案+初步判断的错误原因，形成连贯的语义描述\n3. topics 提取涉及的核心知识点，至少1个\n4. possible_errors 分析学生可能的错误原因，如：概念混淆、计算错误、审题不清、方法错误等\n5. question_type 判断主要题型\n6. 只输出JSON，不要输出其他内容', 'ANALYSIS', 1, 0, '2026-05-15 01:29:54', '2026-05-15 01:29:54');
INSERT INTO `ai_skill` VALUES (3, '最终分析专家', '结合相似案例进行深度分析', '你是一位资深的教育分析师。请结合以下信息对学生试卷进行深度分析。\n\n基本信息：\n- 学科：{{subject}}\n- 年级：{{grade}}\n\n试卷识别结果：\n{{vision_result}}\n\n初次分析结果：\n{{initial_analysis}}\n\n相似教学案例参考：\n{{similar_cases}}\n\n请综合以上信息，按照以下JSON格式输出最终分析报告：\n{\n  \"summary\": {\n    \"totalScore\": 100,\n    \"actualScore\": 0,\n    \"scoreRate\": \"0%\",\n    \"level\": \"待评估\",\n    \"overallComment\": \"\"\n  },\n  \"issueAnalysis\": [\n    {\n      \"type\": \"问题类型名称\",\n      \"severity\": \"HIGH/MEDIUM/LOW\",\n      \"description\": \"问题描述\",\n      \"affectedQuestions\": [\"受影响的题号\"],\n      \"suggestion\": \"改进建议\"\n    }\n  ],\n  \"questionDetails\": [\n    {\n      \"questionNumber\": \"题号\",\n      \"content\": \"题目内容\",\n      \"studentAnswer\": \"学生答案\",\n      \"correctAnswer\": \"正确答案\",\n      \"score\": 0,\n      \"maxScore\": 10,\n      \"analysis\": \"详细分析\"\n    }\n  ],\n  \"knowledgePointAnalysis\": [\n    {\n      \"name\": \"知识点名称\",\n      \"masteryLevel\": \"high/medium/low\",\n      \"suggestion\": \"学习建议\"\n    }\n  ],\n  \"improvementPlan\": {\n    \"shortTerm\": [\"短期改进项\"],\n    \"longTerm\": [\"长期改进项\"],\n    \"recommendedResources\": [\"推荐资源\"]\n  }\n}\n\n分析要求：\n1. 综合利用相似教学案例中的经验来辅助分析\n2. 识别马虎粗心、基础不牢、应用能力弱等典型问题\n3. 对每个知识点的掌握程度进行量化评估\n4. 给出具体可行的改进建议\n5. 如果有相似案例，请在分析中参考其教学经验', 'ANALYSIS', 1, 1, '2026-05-15 01:29:54', '2026-05-15 01:29:54');

-- ----------------------------
-- Table structure for analysis_task
-- ----------------------------
DROP TABLE IF EXISTS `analysis_task`;
CREATE TABLE `analysis_task`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `task_id` varchar(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务ID(UUID)',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务标题',
  `subject` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '学科',
  `grade` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '年级',
  `skill_id` bigint(20) NULL DEFAULT NULL COMMENT 'Skill ID',
  `ai_config_id` bigint(20) NULL DEFAULT NULL COMMENT 'AI配置ID',
  `file_urls` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '文件URL(JSON数组)',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '补充说明',
  `analysis_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '分析类型(EXAM/SINGLE/HANDWRITING)',
  `status` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'PENDING' COMMENT '状态(PENDING/PROCESSING/COMPLETED/FAILED)',
  `progress` int(11) NULL DEFAULT 0 COMMENT '进度(0-100)',
  `current_step` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '当前步骤',
  `result` json NULL COMMENT '分析结果',
  `error_message` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '错误信息',
  `input_tokens` int(11) NULL DEFAULT 0 COMMENT '输入Token数',
  `output_tokens` int(11) NULL DEFAULT 0 COMMENT '输出Token数',
  `total_tokens` int(11) NULL DEFAULT 0 COMMENT '总Token数',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `start_time` datetime NULL DEFAULT NULL COMMENT '开始分析时间',
  `complete_time` datetime NULL DEFAULT NULL COMMENT '完成时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `task_id`(`task_id`) USING BTREE,
  INDEX `idx_user_id`(`user_id`) USING BTREE,
  INDEX `idx_task_id`(`task_id`) USING BTREE,
  INDEX `idx_status`(`status`) USING BTREE,
  INDEX `idx_create_time`(`create_time`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '分析任务表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of analysis_task
-- ----------------------------

-- ----------------------------
-- Table structure for captcha
-- ----------------------------
DROP TABLE IF EXISTS `captcha`;
CREATE TABLE `captcha`  (
  `id` varchar(36) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '验证码ID',
  `code` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '验证码',
  `expire_time` datetime NOT NULL COMMENT '过期时间',
  `used` tinyint(4) NOT NULL DEFAULT 0 COMMENT '是否已使用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_expire_time`(`expire_time`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '验证码表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of captcha
-- ----------------------------

-- ----------------------------
-- Table structure for minio_config
-- ----------------------------
DROP TABLE IF EXISTS `minio_config`;
CREATE TABLE `minio_config`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `endpoint` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '服务地址',
  `access_key` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '访问密钥(加密存储)',
  `secret_key` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '秘密密钥(加密存储)',
  `bucket_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '存储桶名称',
  `region` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'us-east-1' COMMENT '区域',
  `status` tinyint(4) NOT NULL DEFAULT 1 COMMENT '状态',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = 'Minio配置表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of minio_config
-- ----------------------------
INSERT INTO `minio_config` VALUES (1, 'http://localhost:9000', 'minio-access-key-here', 'minio-secret-key-here', 'study-analysis', 'us-east-1', 1, '2026-05-15 01:29:54', '2026-05-15 01:29:54');

-- ----------------------------
-- Table structure for sys_user
-- ----------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '用户名',
  `password` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '密码(bcrypt加密)',
  `real_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '真实姓名',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '邮箱',
  `role` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'USER' COMMENT '角色:USER/ADMIN',
  `status` tinyint(4) NOT NULL DEFAULT 1 COMMENT '状态:0禁用1启用',
  `last_login_time` datetime NULL DEFAULT NULL COMMENT '最后登录时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `username`(`username`) USING BTREE,
  INDEX `idx_username`(`username`) USING BTREE,
  INDEX `idx_role`(`role`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '用户表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of sys_user
-- ----------------------------
-- 默认账号 admin / admin123（bcrypt 哈希），导入后请立即在系统内修改密码
INSERT INTO `sys_user` VALUES (1, 'admin', '$2a$10$hz4JckMAxzvjSFaWVKPyMOS6P5zx8JSuwleR/MlfrEPu1gY4uZHma', '系统管理员', NULL, NULL, 'ADMIN', 1, '2026-05-15 12:57:25', '2026-05-15 01:29:54', '2026-05-15 01:29:54');

-- ----------------------------
-- Table structure for system_config
-- ----------------------------
DROP TABLE IF EXISTS `system_config`;
CREATE TABLE `system_config`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `config_key` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '配置键',
  `config_value` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '配置值',
  `description` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '配置说明',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `config_key`(`config_key`) USING BTREE,
  UNIQUE INDEX `idx_config_key`(`config_key`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '系统配置表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of system_config
-- ----------------------------
INSERT INTO `system_config` VALUES (1, 'vector_search_top_k', '3', '向量检索返回的相似案例数量', '2026-05-15 01:29:54', '2026-05-15 01:37:47');

-- ----------------------------
-- Table structure for token_blacklist
-- ----------------------------
DROP TABLE IF EXISTS `token_blacklist`;
CREATE TABLE `token_blacklist`  (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `token` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT 'Token值',
  `expire_time` datetime NOT NULL COMMENT '过期时间',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_expire_time`(`expire_time`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = 'Token黑名单表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of token_blacklist
-- ----------------------------
INSERT INTO `token_blacklist` VALUES (1, 'eyJhbGciOiJIUzM4NCJ9.eyJyb2xlIjoiQURNSU4iLCJ0b2tlblR5cGUiOiJhY2Nlc3MiLCJ1c2VySWQiOjEsInVzZXJuYW1lIjoiYWRtaW4iLCJzdWIiOiJhZG1pbiIsImlhdCI6MTc3ODc3MzU5NywiZXhwIjoxNzc4NzgwNzk3fQ.i3WlVAMmZNpN8DA7DAUc_ODOj0fY2fPCkl0mzkTVoMsaJJH41tf4r1kUZmEJidb4', '2026-05-16 12:57:12', '2026-05-15 12:57:12');

SET FOREIGN_KEY_CHECKS = 1;
