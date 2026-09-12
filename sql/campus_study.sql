-- 校园智学助手数据库脚本（MySQL 8.0，人工审核定稿）
CREATE DATABASE IF NOT EXISTS campus_study
DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE campus_study;
-- 1. 用户表
CREATE TABLE sys_user (
user_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户编号',
username VARCHAR(50) NOT NULL COMMENT '登录用户名',
password VARCHAR(100) NOT NULL COMMENT 'bcrypt 加盐哈希后的密码',
nickname VARCHAR(50) DEFAULT NULL COMMENT '昵称',
student_no VARCHAR(20) DEFAULT NULL COMMENT '学号',
college VARCHAR(50) DEFAULT NULL COMMENT '学院',
major VARCHAR(50) DEFAULT NULL COMMENT '专业',
grade SMALLINT DEFAULT NULL COMMENT '入学年份',
avatar VARCHAR(255) DEFAULT NULL COMMENT '头像 URL',
role TINYINT NOT NULL DEFAULT 0 COMMENT '0 学生 1 管理员',
credit_score DECIMAL(3,2) NOT NULL DEFAULT 5.00 COMMENT '信用分',
status TINYINT NOT NULL DEFAULT 1 COMMENT '1 正常 0 禁用',
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除 0 否 1 是',
PRIMARY KEY (user_id),
UNIQUE KEY uk_username (username),
UNIQUE KEY uk_student_no (student_no),
KEY idx_role_status (role, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';
-- 2. 课程表
CREATE TABLE course (
course_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '课程编号',
course_code VARCHAR(20) NOT NULL COMMENT '课程代码',
course_name VARCHAR(100) NOT NULL COMMENT '课程名称',
college VARCHAR(50) DEFAULT NULL COMMENT '开课学院',
major VARCHAR(50) DEFAULT NULL COMMENT '面向专业',
credit DECIMAL(3,1) DEFAULT NULL COMMENT '学分',
teacher VARCHAR(50) DEFAULT NULL COMMENT '任课教师',
cover_url VARCHAR(255) DEFAULT NULL COMMENT '封面 URL',
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
PRIMARY KEY (course_id),
UNIQUE KEY uk_course_code (course_code),
KEY idx_course_college (college)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='课程表';
-- 3. 二手学习资料表
CREATE TABLE study_material (
material_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '资料编号',
seller_id BIGINT NOT NULL COMMENT '卖家编号',
course_id BIGINT NOT NULL COMMENT '课程编号',
title VARCHAR(100) NOT NULL COMMENT '标题',
category TINYINT NOT NULL COMMENT '1 教材 2 笔记 3 考研真题 4 复习 PPT 5 电子题库',
price DECIMAL(10,2) NOT NULL COMMENT '售价',
original_price DECIMAL(10,2) DEFAULT NULL COMMENT '原价',
condition_level TINYINT NOT NULL COMMENT '1 七成新及以下 2 八成新 3 九成新 4 全新',
description TEXT COMMENT '描述',
cover_url VARCHAR(255) DEFAULT NULL COMMENT '封面 URL',
images JSON DEFAULT NULL COMMENT '图片 URL 数组',
status TINYINT NOT NULL DEFAULT 0 COMMENT '0 待审核 1 在售 2 已锁定 3 已售出 4 已下架 5 驳回',
audit_remark VARCHAR(255) DEFAULT NULL COMMENT '审核意见',
view_count INT NOT NULL DEFAULT 0 COMMENT '浏览量',
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
PRIMARY KEY (material_id),
KEY idx_material_search (course_id, category, status, price),
KEY idx_material_seller (seller_id),
KEY idx_material_created (status, created_at),
CONSTRAINT fk_material_seller FOREIGN KEY (seller_id) REFERENCES sys_user (user_id)
ON DELETE RESTRICT ON UPDATE RESTRICT,
CONSTRAINT fk_material_course FOREIGN KEY (course_id) REFERENCES course (course_id)
ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='二手学习资料表';
-- 4. 订单表
CREATE TABLE trade_order (
order_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '订单编号',
order_no VARCHAR(32) NOT NULL COMMENT '订单号',
material_id BIGINT NOT NULL COMMENT '资料编号',
buyer_id BIGINT NOT NULL COMMENT '买家编号',
seller_id BIGINT NOT NULL COMMENT '卖家编号（冗余）',
amount DECIMAL(10,2) NOT NULL COMMENT '成交金额快照',
trade_type TINYINT NOT NULL COMMENT '1 线下面交 2 线上支付',
status TINYINT NOT NULL DEFAULT 0 COMMENT '0 待确认 1 待支付 2 待面交/已支付 3 已完成 4 已取消 5 超时关闭',
pay_time DATETIME DEFAULT NULL COMMENT '支付时间',
finish_time DATETIME DEFAULT NULL COMMENT '完成时间',
expire_time DATETIME DEFAULT NULL COMMENT '超时关闭时间',
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
PRIMARY KEY (order_id),
UNIQUE KEY uk_order_no (order_no),
KEY idx_order_buyer (buyer_id, created_at),
KEY idx_order_seller (seller_id, created_at),
KEY idx_order_material (material_id),
CONSTRAINT fk_order_material FOREIGN KEY (material_id) REFERENCES study_material (material_id)
ON DELETE RESTRICT ON UPDATE RESTRICT,
CONSTRAINT fk_order_buyer FOREIGN KEY (buyer_id) REFERENCES sys_user (user_id)
ON DELETE RESTRICT ON UPDATE RESTRICT,
CONSTRAINT fk_order_seller FOREIGN KEY (seller_id) REFERENCES sys_user (user_id)
ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单表';
-- 5. 评价表
CREATE TABLE review (
review_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '评价编号',
order_id BIGINT NOT NULL COMMENT '订单编号',
reviewer_id BIGINT NOT NULL COMMENT '评价人',
reviewee_id BIGINT NOT NULL COMMENT '被评价人',
rating TINYINT NOT NULL COMMENT '1~5 星',
content VARCHAR(500) DEFAULT NULL COMMENT '评价内容',
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
PRIMARY KEY (review_id),
UNIQUE KEY uk_order_reviewer (order_id, reviewer_id),
CONSTRAINT fk_review_order FOREIGN KEY (order_id) REFERENCES trade_order (order_id)
ON DELETE RESTRICT ON UPDATE RESTRICT,
CONSTRAINT fk_review_reviewer FOREIGN KEY (reviewer_id) REFERENCES sys_user (user_id)
ON DELETE RESTRICT ON UPDATE RESTRICT,
CONSTRAINT fk_review_reviewee FOREIGN KEY (reviewee_id) REFERENCES sys_user (user_id)
ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评价表';
-- 6. 社区帖子表
CREATE TABLE community_post (
post_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '帖子编号',
user_id BIGINT NOT NULL COMMENT '作者编号',
course_id BIGINT DEFAULT NULL COMMENT '所属课程',
title VARCHAR(100) NOT NULL COMMENT '标题',
content TEXT NOT NULL COMMENT '正文',
images JSON DEFAULT NULL COMMENT '图片 URL 数组',
like_count INT NOT NULL DEFAULT 0 COMMENT '点赞数',
reply_count INT NOT NULL DEFAULT 0 COMMENT '回复数（冗余）',
status TINYINT NOT NULL DEFAULT 0 COMMENT '0 正常 1 隐藏',
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
PRIMARY KEY (post_id),
KEY idx_post_user (user_id),
KEY idx_post_course_created (course_id, created_at),
CONSTRAINT fk_post_user FOREIGN KEY (user_id) REFERENCES sys_user (user_id)
ON DELETE RESTRICT ON UPDATE RESTRICT,
CONSTRAINT fk_post_course FOREIGN KEY (course_id) REFERENCES course (course_id)
ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='社区帖子表';
-- 7. 帖子回复表（辅助表）
CREATE TABLE post_comment (
comment_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '回复编号',
post_id BIGINT NOT NULL COMMENT '帖子编号',
user_id BIGINT NOT NULL COMMENT '回复人',
content VARCHAR(500) NOT NULL COMMENT '回复内容',
like_count INT NOT NULL DEFAULT 0 COMMENT '点赞数',
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
PRIMARY KEY (comment_id),
KEY idx_comment_post (post_id, created_at),
CONSTRAINT fk_comment_post FOREIGN KEY (post_id) REFERENCES community_post (post_id)
ON DELETE CASCADE ON UPDATE RESTRICT,
CONSTRAINT fk_comment_user FOREIGN KEY (user_id) REFERENCES sys_user (user_id)
ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='帖子回复表';
-- 8. AI 问答记录表
CREATE TABLE ai_chat_record (
chat_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录编号',
user_id BIGINT NOT NULL COMMENT '提问用户',
course_id BIGINT DEFAULT NULL COMMENT '关联课程',
question TEXT NOT NULL COMMENT '问题',
answer MEDIUMTEXT NOT NULL COMMENT '回答',
cited_materials JSON DEFAULT NULL COMMENT '引用资料 ID 数组',
response_ms INT DEFAULT NULL COMMENT '首字响应耗时（毫秒）',
feedback TINYINT NOT NULL DEFAULT 0 COMMENT '0 未评价 1 有用 2 没用',
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
PRIMARY KEY (chat_id),
KEY idx_chat_user_created (user_id, created_at),
KEY idx_chat_course (course_id),
CONSTRAINT fk_chat_user FOREIGN KEY (user_id) REFERENCES sys_user (user_id)
ON DELETE RESTRICT ON UPDATE RESTRICT,
CONSTRAINT fk_chat_course FOREIGN KEY (course_id) REFERENCES course (course_id)
ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 问答记录表';
-- 9. 复习计划表
CREATE TABLE study_plan (
plan_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '计划编号',
user_id BIGINT NOT NULL COMMENT '用户编号',
course_id BIGINT NOT NULL COMMENT '课程编号',
title VARCHAR(100) NOT NULL COMMENT '计划标题',
exam_date DATE NOT NULL COMMENT '考试日期',
daily_minutes SMALLINT NOT NULL DEFAULT 60 COMMENT '每日学习分钟数',
progress TINYINT NOT NULL DEFAULT 0 COMMENT '完成进度 0~100',
status TINYINT NOT NULL DEFAULT 1 COMMENT '1 进行中 2 已完成 3 已放弃',
tasks JSON DEFAULT NULL COMMENT '每日任务数组',
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
PRIMARY KEY (plan_id),
KEY idx_plan_user_status (user_id, status),
KEY idx_plan_course (course_id),
CONSTRAINT fk_plan_user FOREIGN KEY (user_id) REFERENCES sys_user (user_id)
ON DELETE RESTRICT ON UPDATE RESTRICT,
CONSTRAINT fk_plan_course FOREIGN KEY (course_id) REFERENCES course (course_id)
ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='复习计划表';
-- 10. 通知表（辅助表）
CREATE TABLE notification (
notice_id BIGINT NOT NULL AUTO_INCREMENT COMMENT '通知编号',
user_id BIGINT NOT NULL COMMENT '接收用户',
title VARCHAR(100) NOT NULL COMMENT '标题',
content VARCHAR(500) NOT NULL COMMENT '内容',
type TINYINT NOT NULL DEFAULT 4 COMMENT '1 订单 2 审核 3 社区 4 系统',
is_read TINYINT NOT NULL DEFAULT 0 COMMENT '0 未读 1 已读',
created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
PRIMARY KEY (notice_id),
KEY idx_notice_user_read (user_id, is_read, created_at),
CONSTRAINT fk_notice_user FOREIGN KEY (user_id) REFERENCES sys_user (user_id)
ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='通知表';
-- 初始化数据（示例）
INSERT INTO sys_user (username, password, nickname, student_no, college, major, grade, role)
VALUES ('admin', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5B0qhlRZ0h1f5kq0', '管理员', '2023444319',
'计算机科学与工程学院', '计算机科学与技术', 2023, 1);
INSERT INTO course (course_code, course_name, college, major, credit, teacher)
VALUES ('CS201', '数据结构', '计算机科学与工程学院', '计算机科学与技术', 4.0, '张老师');
