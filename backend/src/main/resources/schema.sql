-- AI学情分析系统数据库初始化脚本

CREATE DATABASE IF NOT EXISTS study_analysis DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE study_analysis;

-- 用户表
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(100) NOT NULL COMMENT '密码(bcrypt加密)',
    real_name VARCHAR(50) NOT NULL COMMENT '真实姓名',
    phone VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    email VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    role VARCHAR(10) NOT NULL DEFAULT 'USER' COMMENT '角色:USER/ADMIN',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态:0禁用1启用',
    last_login_time DATETIME DEFAULT NULL COMMENT '最后登录时间',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_username (username),
    INDEX idx_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- AI配置表
CREATE TABLE IF NOT EXISTS ai_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    name VARCHAR(50) NOT NULL COMMENT '配置名称',
    provider VARCHAR(20) NOT NULL COMMENT '服务商(OPENAI/BAIDU/ZHIPU/CUSTOM)',
    api_key VARCHAR(200) NOT NULL COMMENT 'API Key(加密存储)',
    api_url VARCHAR(200) NOT NULL COMMENT 'API地址',
    model VARCHAR(50) NOT NULL COMMENT '模型名称',
    max_tokens INT DEFAULT 4000 COMMENT '最大Token数',
    temperature DECIMAL(3,2) DEFAULT 0.70 COMMENT '温度参数',
    timeout INT DEFAULT 60 COMMENT '超时时间(秒)',
    supports_vision TINYINT DEFAULT 0 COMMENT '是否支持多模态',
    supports_streaming TINYINT DEFAULT 0 COMMENT '是否支持流式输出',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态',
    is_default TINYINT NOT NULL DEFAULT 0 COMMENT '是否默认配置',
    config_category VARCHAR(20) NOT NULL DEFAULT 'ANALYSIS' COMMENT '配置类别: VISION/ANALYSIS',
    selection_strategy VARCHAR(20) NOT NULL DEFAULT 'DEFAULT_FIRST' COMMENT '选择策略: RANDOM/DEFAULT_FIRST',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_provider (provider),
    INDEX idx_status (status),
    INDEX idx_config_category (config_category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI配置表';

-- Prompt提示词表
CREATE TABLE IF NOT EXISTS ai_skill (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    name VARCHAR(50) NOT NULL COMMENT '名称',
    description VARCHAR(200) NOT NULL COMMENT '描述',
    content TEXT NOT NULL COMMENT '提示词内容',
    category VARCHAR(20) NOT NULL COMMENT '分类(VISION/INITIAL_ANALYSIS/FINAL_ANALYSIS)',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态',
    is_default TINYINT NOT NULL DEFAULT 0 COMMENT '是否默认',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_category (category),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Prompt提示词表';

-- Minio配置表
CREATE TABLE IF NOT EXISTS minio_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    endpoint VARCHAR(200) NOT NULL COMMENT '服务地址',
    access_key VARCHAR(100) NOT NULL COMMENT '访问密钥(加密存储)',
    secret_key VARCHAR(100) NOT NULL COMMENT '秘密密钥(加密存储)',
    bucket_name VARCHAR(50) NOT NULL COMMENT '存储桶名称',
    region VARCHAR(50) DEFAULT 'us-east-1' COMMENT '区域',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Minio配置表';

-- 分析任务表
CREATE TABLE IF NOT EXISTS analysis_task (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    task_id VARCHAR(36) NOT NULL UNIQUE COMMENT '任务ID(UUID)',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    title VARCHAR(100) NOT NULL COMMENT '任务标题',
    subject VARCHAR(20) DEFAULT NULL COMMENT '学科',
    grade VARCHAR(20) DEFAULT NULL COMMENT '年级',
    skill_id BIGINT DEFAULT NULL COMMENT 'Skill ID',
    ai_config_id BIGINT DEFAULT NULL COMMENT 'AI配置ID',
    file_urls TEXT COMMENT '文件URL(JSON数组)',
    description VARCHAR(500) DEFAULT NULL COMMENT '补充说明',
    analysis_type VARCHAR(20) NOT NULL COMMENT '分析类型(EXAM/SINGLE/HANDWRITING)',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态(PENDING/PROCESSING/COMPLETED/FAILED)',
    progress INT DEFAULT 0 COMMENT '进度(0-100)',
    current_step VARCHAR(30) DEFAULT NULL COMMENT '当前步骤',
    result JSON DEFAULT NULL COMMENT '分析结果',
    error_message VARCHAR(500) DEFAULT NULL COMMENT '错误信息',
    input_tokens INT DEFAULT 0 COMMENT '输入Token数',
    output_tokens INT DEFAULT 0 COMMENT '输出Token数',
    total_tokens INT DEFAULT 0 COMMENT '总Token数',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    start_time DATETIME DEFAULT NULL COMMENT '开始分析时间',
    complete_time DATETIME DEFAULT NULL COMMENT '完成时间',
    INDEX idx_user_id (user_id),
    INDEX idx_task_id (task_id),
    INDEX idx_status (status),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分析任务表';

-- Token黑名单表
CREATE TABLE IF NOT EXISTS token_blacklist (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    token VARCHAR(500) NOT NULL COMMENT 'Token值',
    expire_time DATETIME NOT NULL COMMENT '过期时间',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_expire_time (expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Token黑名单表';

-- 验证码表
CREATE TABLE IF NOT EXISTS captcha (
    id VARCHAR(36) NOT NULL PRIMARY KEY  COMMENT '验证码ID',
    code VARCHAR(10) NOT NULL COMMENT '验证码',
    expire_time DATETIME NOT NULL COMMENT '过期时间',
    used TINYINT NOT NULL DEFAULT 0 COMMENT '是否已使用',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_expire_time (expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='验证码表';

-- 插入默认管理员账号 (密码: admin123，部署后请立即在系统内修改密码)
INSERT INTO sys_user (username, password, real_name, role, status) VALUES
('admin', '$2a$10$hz4JckMAxzvjSFaWVKPyMOS6P5zx8JSuwleR/MlfrEPu1gY4uZHma', '系统管理员', 'ADMIN', 1);

-- 插入默认AI配置
INSERT INTO ai_config (name, provider, api_key, api_url, model, max_tokens, temperature, timeout, supports_vision, supports_streaming, status, is_default, config_category, selection_strategy) VALUES
('OpenAI GPT-4', 'OPENAI', 'sk-your-api-key-here', 'https://api.openai.com/v1', 'gpt-4-vision-preview', 4000, 0.70, 60, 1, 1, 1, 1, 'ANALYSIS', 'DEFAULT_FIRST');

-- 插入默认Prompt
INSERT INTO ai_skill (name, description, content, category, status, is_default) VALUES
('视觉理解专家', '适用于试卷图片的结构化识别', '你是一位专业的视觉识别和教育分析专家。请对图片中的试卷内容进行精确识别和结构化提取。\n\n请严格按照以下JSON格式输出，不要输出任何其他内容：\n{\n  "questions": [\n    {\n      "number": "题号",\n      "content": "题目完整内容",\n      "studentAnswer": "学生填写的答案",\n      "steps": ["学生解题步骤1", "学生解题步骤2"],\n      "diagramSemantics": "如果题目包含图形/图表，描述其语义结构；如果没有则为空字符串"\n    }\n  ]\n}\n\n要求：\n1. 逐题识别，不遗漏任何题目\n2. 准确提取学生的原始答案和解题步骤\n3. 如果有图形（函数图、几何图形、统计图表等），用文字描述其关键语义信息\n4. steps 数组如果无法识别则返回空数组 []\n5. 只输出JSON，不要输出分析或解释', 'VISION', 1, 1),
('初次分析专家', '用于识别学科、知识点和错因', '你是一位专业的教育分析师。请根据以下试卷识别结果，分析每道题目的学科、知识点和可能的错误原因。\n\n试卷识别结果：\n{{vision_result}}\n\n请严格按照以下JSON格式输出，不要输出任何其他内容：\n{\n  "subject": "学科名称",\n  "query_text": "将所有题目、学生答案和错因整合为一段语义文本，用于向量检索",\n  "topics": ["知识点1", "知识点2"],\n  "possible_errors": ["错因1", "错因2"],\n  "question_type": "题目类型（如：选择、填空、计算、证明、简答、论述）"\n}\n\n要求：\n1. subject 从以下选择：数学、语文、英语、物理、化学、生物、历史、地理、政治\n2. query_text 应包含：题目内容+学生答案+初步判断的错误原因，形成连贯的语义描述\n3. topics 提取涉及的核心知识点，至少1个\n4. possible_errors 分析学生可能的错误原因，如：概念混淆、计算错误、审题不清、方法错误等\n5. question_type 判断主要题型\n6. 只输出JSON，不要输出其他内容', 'INITIAL_ANALYSIS', 1, 1),
('最终分析专家', '结合相似案例进行深度分析', '你是一位资深的教育分析师。请结合以下信息对学生试卷进行深度分析。\n\n基本信息：\n- 学科：{{subject}}\n- 年级：{{grade}}\n\n试卷识别结果：\n{{vision_result}}\n\n初次分析结果：\n{{initial_analysis}}\n\n相似教学案例参考：\n{{similar_cases}}\n\n请综合以上信息，按照以下JSON格式输出最终分析报告：\n{\n  "summary": {\n    "totalScore": 100,\n    "actualScore": 0,\n    "scoreRate": "0%",\n    "level": "待评估",\n    "overallComment": ""\n  },\n  "issueAnalysis": [\n    {\n      "type": "问题类型名称",\n      "severity": "HIGH/MEDIUM/LOW",\n      "description": "问题描述",\n      "affectedQuestions": ["受影响的题号"],\n      "suggestion": "改进建议"\n    }\n  ],\n  "questionDetails": [\n    {\n      "questionNumber": "题号",\n      "content": "题目内容",\n      "studentAnswer": "学生答案",\n      "correctAnswer": "正确答案",\n      "score": 0,\n      "maxScore": 10,\n      "analysis": "详细分析"\n    }\n  ],\n  "knowledgePointAnalysis": [\n    {\n      "name": "知识点名称",\n      "masteryLevel": "high/medium/low",\n      "suggestion": "学习建议"\n    }\n  ],\n  "improvementPlan": {\n    "shortTerm": ["短期改进项"],\n    "longTerm": ["长期改进项"],\n    "recommendedResources": ["推荐资源"]\n  }\n}\n\n分析要求：\n1. 综合利用相似教学案例中的经验来辅助分析\n2. 识别马虎粗心、基础不牢、应用能力弱等典型问题\n3. 对每个知识点的掌握程度进行量化评估\n4. 给出具体可行的改进建议\n5. 如果有相似案例，请在分析中参考其教学经验', 'FINAL_ANALYSIS', 1, 1);

-- 系统配置表
CREATE TABLE IF NOT EXISTS system_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    config_key VARCHAR(50) NOT NULL UNIQUE COMMENT '配置键',
    config_value VARCHAR(200) NOT NULL COMMENT '配置值',
    description VARCHAR(200) DEFAULT NULL COMMENT '配置说明',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE INDEX idx_config_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';

-- 插入默认系统配置
INSERT INTO system_config (config_key, config_value, description) VALUES
('vector_search_top_k', '5', '向量检索返回的相似案例数量');

-- 插入默认Minio配置（密钥为占位符，部署后通过管理后台填写真实值）
INSERT INTO minio_config (endpoint, access_key, secret_key, bucket_name, region, status) VALUES
('http://localhost:9000', 'minio-access-key-here', 'minio-secret-key-here', 'study-analysis', 'us-east-1', 1);

-- 教学案例表
CREATE TABLE IF NOT EXISTS question_case (
    id VARCHAR(64) NOT NULL PRIMARY KEY COMMENT 'UUID，与Milvus中一致',
    document VARCHAR(8192) NOT NULL COMMENT '语义文本（题目+学生答案+错因）',
    subject VARCHAR(32) NOT NULL COMMENT '学科',
    topics VARCHAR(512) NOT NULL DEFAULT '[]' COMMENT '知识点JSON数组',
    question_type VARCHAR(32) NOT NULL COMMENT '题型',
    difficulty VARCHAR(16) NOT NULL COMMENT '难度: easy/medium/hard',
    possible_errors VARCHAR(1024) NOT NULL DEFAULT '[]' COMMENT '错因标签JSON数组',
    source VARCHAR(128) NOT NULL DEFAULT '管理员录入' COMMENT '来源',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_subject (subject),
    INDEX idx_difficulty (difficulty),
    INDEX idx_question_type (question_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='教学案例表';
