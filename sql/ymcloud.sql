SET NAMES utf8mb4;

CREATE TABLE `user` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) NOT NULL COMMENT '登录用户名（唯一）',
  `password` varchar(255) NOT NULL COMMENT 'BCrypt 密码哈希',
  `nickname` varchar(50) DEFAULT NULL COMMENT '昵称',
  `sex` tinyint DEFAULT '0' COMMENT '性别：0=保密，1=男，2=女',
  `email` varchar(255) NOT NULL COMMENT '邮箱',
  `avatar` varchar(512) DEFAULT NULL COMMENT '头像 URL',
  `school` varchar(255) DEFAULT NULL COMMENT '学校',
  `signature` text COMMENT '个性签名',
  `blog` varchar(512) DEFAULT NULL COMMENT '博客链接',
  `login_ip` varchar(45) DEFAULT NULL COMMENT '最后登录 IP',
  `login_date` datetime DEFAULT NULL COMMENT '最后登录时间',
  `role` VARCHAR(32) NOT NULL DEFAULT 'USER' COMMENT '固定角色',
  CONSTRAINT chk_user_role CHECK (BINARY role IN ('ROOT', 'ADMIN', 'CONTEST_ADMIN', 'PROBLEM_ADMIN', 'USER')),
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '账号状态：1=正常，0=禁用',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `username` (`username`) USING BTREE,
  UNIQUE KEY `email` (`email`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='用户表';

CREATE TABLE `system_setting` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `setting_key` varchar(128) NOT NULL COMMENT '配置键',
  `setting_value` varchar(512) NOT NULL COMMENT '配置值',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uniq_setting_key` (`setting_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统配置表';

CREATE TABLE `language` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '语言ID',
  `name` varchar(100) NOT NULL COMMENT '语言名称：C++、C、Java、Python',
  `image` varchar(100) NOT NULL COMMENT '兼容语言镜像元数据，不用于执行或校验',
  `env` varchar(100) NOT NULL COMMENT '兼容环境元数据，不用于执行或校验',
  `version` varchar(100) DEFAULT NULL COMMENT '语言版本信息，如 g++ 9.4 / Python 3.10',
  `content_type` varchar(100) DEFAULT NULL COMMENT 'MIME类型，用于前端代码高亮，如 text/x-c++src',
  `file_name` varchar(100) NOT NULL COMMENT '默认文件名，如main.py,Main.java,main.cpp,main.c',
  `file_extension` varchar(20) NOT NULL COMMENT '默认文件扩展名，如 .cpp、.py',
  `compile_cmd` text COMMENT '编译指令，编译型语言需要，如 g++ main.cpp -o main',
  `run_cmd` text COMMENT '运行指令，如 ./main、python3 main.py',
  `template_code` longtext COMMENT '语言默认代码模板，显示在编辑器中',
  `code_template` longtext COMMENT '题面中用于填空题的嵌套模板',
  `type` tinyint NOT NULL DEFAULT '0' COMMENT '语言类型：0=编译型，1=解释型',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '启用状态：1=启用，0=停用',
  `oj` varchar(100) DEFAULT 'myy' COMMENT '归属OJ标识，自身平台填myy',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `name` (`name`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='编程语言表';

CREATE TABLE `tag_classification` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` varchar(255) NOT NULL COMMENT '标签分类名称',
  `priority` int unsigned NOT NULL DEFAULT '1' COMMENT '分类优先级（数值越小优先级越高）',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='标签分类表';

CREATE TABLE `tag` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '标签ID',
  `name` varchar(255) NOT NULL COMMENT '标签名称',
  `parent_id` bigint unsigned DEFAULT NULL COMMENT '父标签ID',
  `color` varchar(255) DEFAULT NULL COMMENT '标签颜色（如 #ff6600）',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='标签表';

CREATE TABLE `problem` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '题目ID',
  `problem_id` varchar(255) NOT NULL COMMENT '问题的自定义ID，可作为唯一标识，例如YMOJ-1000（本题库），P1005（洛谷）等等',
  `title` varchar(255) NOT NULL COMMENT '题目标题',
  `content` text COMMENT '题目描述内容（题干）',
  `input` text COMMENT '输入描述',
  `output` text COMMENT '输出描述',
  `examples` text COMMENT '题面样例',
  `source` varchar(255) DEFAULT NULL COMMENT '题目来源说明，可为空，不参与判题',
  `difficulty` tinyint NOT NULL DEFAULT '1' COMMENT '难度：1=基础，2=进阶，3=挑战，4=高阶，5=大师',
  `judge_mode` varchar(16) NOT NULL DEFAULT 'default' COMMENT '判题方式：default=普通，spj=特殊，interactive=交互',
  `spj_language` varchar(8) DEFAULT NULL COMMENT '校验器或交互器语言：C++17 testlib',
  `spj_code` mediumtext DEFAULT NULL COMMENT '隐藏校验器或交互器源码',
  `spj_digest` char(64) DEFAULT NULL COMMENT '校验器或交互器源码及编译协议摘要',
  `visibility` tinyint NOT NULL DEFAULT '2' COMMENT '可见性：1=公开，2=私有，3=比赛专属',
  `open_case_result` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否允许查看测试样例结果（0=否，1=是）',
  `time_limit` bigint NOT NULL DEFAULT '1000' COMMENT '时间限制（ms）',
  `memory_limit` bigint NOT NULL DEFAULT '65536' COMMENT '内存限制（KiB）',
  `author_id` bigint unsigned DEFAULT NULL COMMENT '出题人ID（user.id）',
  `author_username` varchar(255) DEFAULT NULL COMMENT '出题人用户名',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `problem_id` (`problem_id`) USING BTREE,
  CONSTRAINT `chk_problem_difficulty` CHECK (`difficulty` BETWEEN 1 AND 5),
  CONSTRAINT `chk_problem_judge_mode` CHECK (`judge_mode` IN ('default','spj','interactive'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='题目表';

CREATE TABLE `problem_tag` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `problem_id` bigint unsigned NOT NULL COMMENT '题目ID',
  `tag_id` bigint unsigned NOT NULL COMMENT '标签ID',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_problem_tag` (`problem_id`,`tag_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='题目-标签关联表';

CREATE TABLE `problem_case` (
  `problem_id` bigint unsigned NOT NULL COMMENT '所属题目主键，对应problem.id',
  `manifest` longtext NOT NULL COMMENT '当前已发布的有序测试点清单，JSON格式',
  `version` bigint NOT NULL DEFAULT 1 COMMENT '当前清单乐观锁版本，首次发布为1',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`problem_id`),
  CONSTRAINT `chk_problem_case_version` CHECK (`version` >= 1),
  CONSTRAINT `chk_problem_case_manifest` CHECK (JSON_VALID(`manifest`))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='题目当前判题测试数据清单';

CREATE TABLE `contest` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '比赛ID',
  `creator_id` bigint unsigned DEFAULT NULL COMMENT '比赛创建者用户ID',
  `creator_username` varchar(255) DEFAULT NULL COMMENT '比赛创建者用户名或主办方',
  `image` varchar(512) DEFAULT NULL COMMENT '比赛Logo图片路径',
  `title` varchar(255) NOT NULL COMMENT '比赛标题',
  `description` text COMMENT '比赛说明内容',
  `source_id` bigint unsigned DEFAULT '0' COMMENT '来源比赛ID（0表示原创，其它为克隆赛ID）',
  `rated` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否计入Rating积分（0=否，1=是）',
  `mode` tinyint NOT NULL DEFAULT '0' COMMENT '赛制模式：0=ACM，1=OI，2=IOI；OI与IOI暂共用最高分规则',
  `style` tinyint NOT NULL DEFAULT '0' COMMENT '比赛类型：0=其他，1=周赛，2=月赛，3=娱乐赛，4=挑战赛',
  `visibility` tinyint NOT NULL DEFAULT '0' COMMENT '访问权限：0=公开，1=密码，2=私有',
  `password` varchar(255) DEFAULT NULL COMMENT '比赛密码（密码模式时使用）',
  `start_time` datetime DEFAULT NULL COMMENT '比赛开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '比赛结束时间',
  `duration` bigint DEFAULT NULL COMMENT '比赛时长（单位：分钟）',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='比赛表';

CREATE TABLE `contest_problem` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
  `display_id` varchar(255) NOT NULL COMMENT '该题目在比赛中的顺序id',
  `contest_id` bigint unsigned NOT NULL COMMENT '比赛id',
  `problem_id` bigint unsigned NOT NULL COMMENT '题目id',
  `display_title` varchar(255) NOT NULL COMMENT '该题目在比赛中的标题，默认为原名字',
  `color` varchar(255) DEFAULT NULL COMMENT '气球颜色',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_contest_display` (`contest_id`,`display_id`) USING BTREE,
  UNIQUE KEY `uk_contest_problem` (`contest_id`,`problem_id`) USING BTREE,
  KEY `idx_problem_contest` (`problem_id`,`contest_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='比赛题目表';

CREATE TABLE `contest_user` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `contest_id` bigint unsigned NOT NULL COMMENT '比赛ID',
  `user_id` bigint unsigned NOT NULL COMMENT '用户ID',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE KEY `uk_contest_user` (`contest_id`,`user_id`) USING BTREE,
  KEY `idx_user_contest` (`user_id`,`contest_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='比赛报名表';

CREATE TABLE `storage_config` (
  `id` bigint NOT NULL COMMENT '应用分配的存储配置主键',
  `config_key` varchar(64) COLLATE utf8mb4_bin NOT NULL COMMENT '配置标识',
  `driver_type` varchar(32) NOT NULL DEFAULT 'S3' COMMENT '存储协议驱动类型',
  `access_key` varchar(255) DEFAULT NULL COMMENT '访问标识',
  `secret_key` varchar(255) DEFAULT NULL COMMENT '访问密钥',
  `bucket_name` varchar(128) NOT NULL COMMENT '对象存储桶',
  `prefix` varchar(255) DEFAULT NULL COMMENT '对象键前缀',
  `endpoint` varchar(512) DEFAULT NULL COMMENT '服务端点主机及端口',
  `domain` varchar(255) DEFAULT NULL COMMENT '自定义访问域名',
  `is_https` char(1) NOT NULL DEFAULT 'Y' COMMENT '是否使用 HTTPS',
  `path_style` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否启用 Path-Style 访问：1=是，0=否',
  `region` varchar(64) DEFAULT NULL COMMENT '服务区域',
  `status` char(1) NOT NULL DEFAULT 'N' COMMENT '是否为默认配置',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `created_by` bigint unsigned DEFAULT NULL COMMENT '创建者用户 ID',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_by` bigint unsigned DEFAULT NULL COMMENT '最后修改者用户 ID',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_storage_key` (`config_key`),
  UNIQUE KEY `uk_storage_default` ((CASE WHEN `status` = 'Y' THEN 1 ELSE NULL END)),
  CHECK (`status` IN ('Y','N')),
  CHECK (`is_https` IN ('Y','N')),
  CHECK (`driver_type` IN ('S3'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='对象存储配置';

CREATE TABLE `file` (
  `id` bigint NOT NULL COMMENT '应用分配的文件主键',
  `file_name` varchar(512) NOT NULL COMMENT '桶内不可变对象键',
  `original_name` varchar(255) NOT NULL COMMENT '原始文件名',
  `file_suffix` varchar(16) NOT NULL DEFAULT '' COMMENT '含点的文件后缀',
  `service` varchar(64) COLLATE utf8mb4_bin NOT NULL COMMENT '存储配置标识',
  `sha256` char(64) DEFAULT NULL COMMENT '完整文件内容小写十六进制 SHA-256，用于同存储配置去重',
  `biz_type` tinyint NOT NULL DEFAULT 0 COMMENT '文件业务类型',
  `biz_id` bigint unsigned DEFAULT NULL COMMENT '业务记录编号',
  `file_type` varchar(128) DEFAULT NULL COMMENT '媒体类型',
  `file_size` bigint unsigned NOT NULL COMMENT '对象字节数',
  `created_by` bigint unsigned DEFAULT NULL COMMENT '创建者用户 ID',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_by` bigint unsigned DEFAULT NULL COMMENT '最后修改者用户 ID',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_file_dedup` (`service`,`sha256`,`file_size`),
  KEY `idx_file_object_key` (`service`,`file_name`),
  KEY `idx_file_business` (`biz_type`,`biz_id`),
  CONSTRAINT `fk_file_storage` FOREIGN KEY (`service`) REFERENCES `storage_config` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件信息';

CREATE TABLE `file_upload_session` (
  `id` bigint NOT NULL COMMENT '分片上传会话雪花主键',
  `uploader_id` bigint unsigned NOT NULL COMMENT '上传者用户 ID',
  `service` varchar(64) COLLATE utf8mb4_bin NOT NULL COMMENT '锁定创建时的存储配置标识',
  `object_key` varchar(512) NOT NULL COMMENT '本次上传独占的桶内对象键',
  `s3_upload_id` varchar(256) NOT NULL COMMENT '对象存储分片上传标识',
  `original_name` varchar(255) NOT NULL COMMENT '原始文件名',
  `file_type` varchar(128) NOT NULL COMMENT '媒体类型',
  `file_size` bigint unsigned NOT NULL COMMENT '声明的完整文件字节数',
  `sha256` char(64) NOT NULL COMMENT '整文件小写十六进制 SHA-256',
  `chunk_size` int unsigned NOT NULL COMMENT '服务端固定分片大小（字节）',
  `total_parts` int unsigned NOT NULL COMMENT '总分片数',
  `biz_type` tinyint NOT NULL COMMENT '文件业务类型',
  `biz_id` bigint unsigned DEFAULT NULL COMMENT '业务记录编号',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '会话状态：0=上传中，1=已完成，2=已中止',
  `file_id` bigint DEFAULT NULL COMMENT '合并完成后生成的逻辑文件 ID',
  `expire_time` datetime NOT NULL COMMENT '会话过期时间',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_session_resume` (`uploader_id`, `service`, `sha256`, `file_size`, `biz_type`, `status`),
  KEY `idx_session_expire` (`status`, `expire_time`),
  KEY `idx_session_service` (`service`),
  CONSTRAINT `fk_upload_session_storage` FOREIGN KEY (`service`) REFERENCES `storage_config` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='分片上传会话表';

CREATE TABLE `judge` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '评测ID',
  `problem_id` bigint unsigned DEFAULT NULL COMMENT '题目ID',
  `problem_title` varchar(255) DEFAULT NULL COMMENT '题目标题',
  `display_id` varchar(100) DEFAULT NULL COMMENT '题目展示ID，例如 ABC100-A',
  `user_id` bigint unsigned NOT NULL COMMENT '用户ID',
  `username` varchar(100) DEFAULT NULL COMMENT '用户名',
  `language` varchar(100) NOT NULL COMMENT '编程语言名称',
  `code` longtext COMMENT '用户提交代码',
  `code_length` int DEFAULT NULL COMMENT '代码长度，单位：字符',
  `status` int DEFAULT '0' COMMENT '评测状态',
  `score` int DEFAULT NULL COMMENT '得分，ACM 模式为 NULL，OI 模式使用',
  `time` bigint DEFAULT '0' COMMENT '执行耗时(ms)',
  `memory` bigint DEFAULT '0' COMMENT '内存使用(KiB)',
  `error_message` mediumtext COMMENT '编译错误/运行时错误信息',
  `share` tinyint NOT NULL DEFAULT '0' COMMENT '是否公开代码：0=私有，1=公开',
  `is_manual` tinyint NOT NULL DEFAULT '0' COMMENT '是否为人工评测记录：0=自动，1=人工',
  `contest_id` bigint unsigned NOT NULL DEFAULT '0' COMMENT '所属比赛ID，非比赛默认为0',
  `contest_problem_id` bigint unsigned DEFAULT '0' COMMENT '比赛题目ID',
  `judge_server` varchar(100) DEFAULT NULL COMMENT '执行判题的机器标识',
  `ip` varchar(255) DEFAULT NULL COMMENT '提交用户IP',
  `version` int DEFAULT '1' COMMENT '乐观锁版本号',
  `execution_id` varchar(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT '当前评测执行标识；历史记录为空',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_created` (`user_id`,`created_time`) USING BTREE,
  KEY `idx_contest_created` (`contest_id`,`created_time`) USING BTREE,
  KEY `idx_contest_display_status` (`contest_id`,`display_id`,`status`) USING BTREE,
  KEY `idx_user_problem_contest` (`user_id`,`problem_id`,`contest_id`) USING BTREE,
  KEY `idx_status` (`status`) USING BTREE,
  KEY `idx_problem_id` (`problem_id`) USING BTREE,
  KEY `idx_contest_display_user_time` (`contest_id`,`created_time`,`display_id`,`user_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='判题记录表';

CREATE TABLE `judge_dispatch` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '持久化任务ID',
  `submission_id` bigint unsigned DEFAULT NULL COMMENT '与任务ID一致；仅同事务预分配时暂为空',
  `execution_id` varchar(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '执行标识，防止旧结果覆盖',
  `user_id` bigint unsigned NOT NULL COMMENT '任务所属用户',
  `strategy` int NOT NULL COMMENT '0正式提交；1自测',
  `problem_id` bigint unsigned DEFAULT NULL,
  `task_payload` longtext NOT NULL COMMENT '不可变消息快照，包含私有代码及自测输入',
  `result_payload` longtext DEFAULT NULL COMMENT '最近接收的有效结果',
  `dispatch_state` int NOT NULL DEFAULT 0 COMMENT '0待发布；1待结果；2已完成',
  `status` int NOT NULL DEFAULT 5,
  `last_result_sequence` int NOT NULL DEFAULT 0,
  `publish_attempts` int NOT NULL DEFAULT 0,
  `recovery_attempts` int NOT NULL DEFAULT 0,
  `next_attempt_time` datetime NOT NULL COMMENT '下次发布或恢复时间（UTC）',
  `published_time` datetime DEFAULT NULL COMMENT '最近发布时间（UTC）',
  `deadline_time` datetime NOT NULL COMMENT '任务总截止时间（UTC）',
  `lease_token` varchar(36) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL,
  `lease_until` datetime DEFAULT NULL COMMENT '发布租约截止时间（UTC）',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uniq_dispatch_submission` (`submission_id`),
  UNIQUE KEY `uniq_dispatch_execution` (`execution_id`),
  KEY `idx_dispatch_pending` (`dispatch_state`,`next_attempt_time`),
  KEY `idx_dispatch_deadline` (`dispatch_state`,`deadline_time`),
  KEY `idx_dispatch_problem` (`problem_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='可靠任务发布与结果幂等状态';

CREATE TABLE `judge_case` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '评测样例记录ID',
  `judge_id` bigint unsigned NOT NULL COMMENT '关联的判题记录ID（judge.id）',
  `case_index` int NOT NULL DEFAULT '1' COMMENT '样例在评测中的顺序编号（从1开始）',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '评测结果',
  `time` bigint DEFAULT NULL COMMENT '运行耗时(ms)',
  `memory` bigint DEFAULT NULL COMMENT '运行内存(KiB)',
  `score` int DEFAULT NULL COMMENT '该样例得分（OI模式下有效）',
  `error_message` longtext COMMENT '运行错误信息（CE、RE、WA等时可能会有）',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录更新时间',
  `output` text COMMENT '用户程序输出（部分信息）',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_judge_id` (`judge_id`) USING BTREE,
  KEY `idx_judge_status` (`judge_id`,`status`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='判题样例结果表';

CREATE TABLE `user_acproblem` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `submission_id` bigint unsigned NOT NULL COMMENT '提交ID',
  `user_id` bigint unsigned NOT NULL COMMENT '用户ID',
  `username` varchar(50) NOT NULL COMMENT '用户名',
  `problem_id` bigint unsigned NOT NULL COMMENT '题目ID',
  `display_id` varchar(255) NOT NULL COMMENT '题目展示ID，例如 YMOJ-1001',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  KEY `idx_user_problem` (`user_id`,`problem_id`) USING BTREE,
  KEY `idx_user_id` (`user_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='用户已AC题目记录表';

CREATE TABLE `announcement` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '公告ID',
  `title` varchar(255) NOT NULL COMMENT '公告标题',
  `content` text NOT NULL COMMENT '公告内容（支持HTML/Markdown）',
  `priority` int NOT NULL DEFAULT '0' COMMENT '公告权重（值越大越靠前）',
  `pinned` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否置顶：1=置顶，0=不置顶',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '1可见，0不可见',
  `author_id` bigint unsigned DEFAULT NULL COMMENT '发布人ID',
  `author_username` varchar(255) DEFAULT NULL COMMENT '发布人用户名',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='公告表';


START TRANSACTION;

INSERT INTO `user` (`id`, `username`, `password`, `nickname`, `sex`, `email`, `status`, `role`) VALUES
    (1, 'admin', '$2a$10$20LHKKmhqgI14NC//MgE8eFHMWO6FvnH7piPZYYGrVGYkmjNPMJzC', '超级管理员', 0, 'admin@example.invalid', 1, 'ROOT');

INSERT INTO `language` (`id`, `name`, `image`, `env`, `version`, `content_type`, `file_name`, `file_extension`, `compile_cmd`, `run_cmd`, `template_code`, `code_template`, `type`, `status`, `oj`) VALUES
    (1, 'C++', 'go-judge:v1.13.3', 'debian12-toolchains', 'G++ 12.2.0 (C++17)', 'text/x-c++src', 'main.cpp', '.cpp', 'g++ -O2 -w -fmax-errors=3 -std=c++17 main.cpp -lm -o main', './main', '#include <iostream>
using namespace std;
int main() {
    int a, b;
    cin >> a >> b;
    cout << a + b << endl;
    return 0;
}', NULL, 0, 1, 'myy'),
    (2, 'C', 'go-judge:v1.13.3', 'debian12-toolchains', 'GCC 12.2.0 (C11)', 'text/x-csrc', 'main.c', '.c', 'gcc -O2 -w -fmax-errors=3 -std=c11 main.c -lm -o main', './main', '#include <stdio.h>
int main() {
    int a, b;
    scanf("%d %d", &a, &b);
    printf("%d\\n", a + b);
    return 0;
}', NULL, 0, 1, 'myy'),
    (3, 'Java', 'go-judge:v1.13.3', 'debian12-toolchains', 'OpenJDK 17.0.20.1', 'text/x-java', 'Main.java', '.java', 'javac -encoding UTF8 Main.java', 'java Main', 'public class Main {
    public static void main(String[] args) throws Exception {
        java.util.Scanner sc = new java.util.Scanner(System.in);
        int a = sc.nextInt(), b = sc.nextInt();
        System.out.println(a + b);
    }
}', NULL, 0, 1, 'myy'),
    (4, 'Python', 'go-judge:v1.13.3', 'debian12-toolchains', 'Python 3.11.2', 'text/x-python', 'main.py', '.py', 'python3 -m py_compile main.py', 'python3 main.py', 'a, b = map(int, input().split())
print(a + b)', NULL, 1, 1, 'myy');

INSERT INTO `system_setting` (`setting_key`, `setting_value`) VALUES
    ('register_enabled', 'true'),
    ('home_carousel', '[]');

INSERT INTO `storage_config` (`id`, `config_key`, `driver_type`, `access_key`, `secret_key`, `bucket_name`, `prefix`, `endpoint`, `is_https`, `path_style`, `region`, `status`, `created_by`, `updated_by`)
VALUES (1, 'silo', 'S3', 'ymcloud-web', 'ymcloud-silo-initial', 'ymcloud', NULL, 'silo:9000', 'N', 1, 'us-east-1', 'Y', 1, 1),
       (2, 'qiniu', 'S3', NULL, NULL, 'ymcloud', NULL, 's3-cn-north-1.qiniucs.com', 'Y', 0, 'cn-north-1', 'N', 1, 1),
       (3, 'aliyun', 'S3', NULL, NULL, 'ymcloud', NULL, 'oss-cn-beijing.aliyuncs.com', 'Y', 0, 'cn-beijing', 'N', 1, 1),
       (4, 'qcloud', 'S3', NULL, NULL, 'ymcloud-1240000000', NULL, 'cos.ap-beijing.myqcloud.com', 'Y', 0, 'ap-beijing', 'N', 1, 1),
       (5, 'image', 'S3', NULL, NULL, 'ymcloud', 'image', 'silo:9000', 'N', 1, 'us-east-1', 'N', 1, 1);

COMMIT;
