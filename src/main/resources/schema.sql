-- ============================================================
-- 课程选课管理系统 数据库脚本（7 张表）
-- 统一约定：ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
-- 使用 CREATE TABLE IF NOT EXISTS，配合 spring.sql.init.mode=always 可重复启动
-- ============================================================

-- 1. 用户表
CREATE TABLE IF NOT EXISTS t_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(50)  NOT NULL COMMENT '登录名',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 哈希',
    role        VARCHAR(20)  NOT NULL COMMENT 'STUDENT / TEACHER / ADMIN',
    name        VARCHAR(50)  NOT NULL COMMENT '姓名',
    student_no  VARCHAR(20)  NULL COMMENT '学号（学生）',
    teacher_no  VARCHAR(20)  NULL COMMENT '工号（教师）',
    phone       VARCHAR(20)  NULL,
    email       VARCHAR(100) NULL,
    create_time DATETIME     NULL,
    update_time DATETIME     NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='用户表';

-- 2. 课程表
CREATE TABLE IF NOT EXISTS t_course (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    course_no       VARCHAR(20)   NOT NULL COMMENT '课程编号',
    course_name     VARCHAR(100)  NOT NULL COMMENT '课程名',
    teacher_id      BIGINT        NOT NULL COMMENT '授课教师，FK t_user.id',
    credit          DECIMAL(3, 1) NOT NULL COMMENT '学分',
    capacity        INT           NOT NULL COMMENT '容量',
    selected_count  INT           NOT NULL DEFAULT 0 COMMENT '已选人数',
    version         INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    time_week       VARCHAR(50)   NOT NULL COMMENT '上课周次，如 1-16',
    weekday         TINYINT       NOT NULL COMMENT '星期几 1~7',
    start_section   TINYINT       NOT NULL COMMENT '开始节次',
    end_section     TINYINT       NOT NULL COMMENT '结束节次',
    semester        VARCHAR(20)   NOT NULL COMMENT '学期，如 2025-2026-1',
    location        VARCHAR(50)   NULL COMMENT '上课地点',
    prerequisite_id BIGINT        NULL COMMENT '先修课程 id，FK t_course.id',
    status          VARCHAR(20)   NOT NULL COMMENT 'DRAFT / PUBLISHED / CLOSED',
    description     TEXT          NULL COMMENT '课程简介',
    create_time     DATETIME      NULL,
    update_time     DATETIME      NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_course_no (course_no),
    KEY idx_course_teacher (teacher_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='课程表';

-- 3. 选课记录表
CREATE TABLE IF NOT EXISTS t_selection (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    student_id  BIGINT      NOT NULL COMMENT 'FK t_user.id',
    course_id   BIGINT      NOT NULL COMMENT 'FK t_course.id',
    status      VARCHAR(20) NOT NULL COMMENT 'SELECTED / WAITING（候补）',
    create_time DATETIME    NULL COMMENT '选课时间（候补按此排序）',
    update_time DATETIME    NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_course (student_id, course_id),
    KEY idx_selection_course (course_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='选课记录表';

-- 4. 选课规则表
CREATE TABLE IF NOT EXISTS t_course_rule (
    id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    semester     VARCHAR(20)   NOT NULL COMMENT '学期',
    max_credit   DECIMAL(4, 1) NOT NULL COMMENT '每生每学期学分上限',
    select_start DATETIME      NOT NULL COMMENT '选课开始时间',
    select_end   DATETIME      NOT NULL COMMENT '选课结束时间',
    drop_end     DATETIME      NOT NULL COMMENT '退课截止时间',
    create_time  DATETIME      NULL,
    update_time  DATETIME      NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_rule_semester (semester)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='选课规则表';

-- 5. 成绩表
CREATE TABLE IF NOT EXISTS t_grade (
    id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    student_id  BIGINT        NOT NULL COMMENT 'FK t_user.id',
    course_id   BIGINT        NOT NULL COMMENT 'FK t_course.id',
    score       DECIMAL(5, 2) NOT NULL COMMENT '0~100',
    record_time DATETIME      NULL COMMENT '录入时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_course_grade (student_id, course_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='成绩表';

-- 6. 公告表
CREATE TABLE IF NOT EXISTS t_announcement (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    title        VARCHAR(200) NOT NULL COMMENT '标题',
    content      TEXT         NULL COMMENT '内容',
    publisher_id BIGINT       NULL COMMENT '发布人，FK t_user.id',
    create_time  DATETIME     NULL,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='公告表';

-- 7. 操作日志表
CREATE TABLE IF NOT EXISTS t_operation_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT       NULL COMMENT '操作人 id',
    username    VARCHAR(50)  NULL COMMENT '操作人用户名',
    action      VARCHAR(50)  NULL COMMENT '动作',
    detail      TEXT         NULL COMMENT '详情',
    ip          VARCHAR(50)  NULL COMMENT 'IP',
    create_time DATETIME     NULL,
    PRIMARY KEY (id),
    KEY idx_log_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='操作日志表';
