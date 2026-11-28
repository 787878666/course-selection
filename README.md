# 课程选课管理系统（course-selection）

一个基于 Spring Boot 3 + Thymeleaf + MyBatis-Plus + MySQL 的课程选课管理系统，覆盖学生选课、教师课程管理与成绩录入、管理员用户/规则/统计后台。

## 项目简介

- 学生：浏览可选课程、搜索、选课、退课、候补、查看我的课程与成绩。
- 教师：管理本人课程（增删改查、发布/关闭）、查看选课名单、录入成绩。
- 管理员：用户管理、选课规则配置、统计报表、公告管理。
- 核心选课逻辑：时间窗口校验、课程状态校验、重复选课校验、时间冲突校验、先修课校验、学分上限校验，以及基于乐观锁的并发容量控制与候补转正。

## 技术栈

- JDK 21
- Spring Boot 3.3.5
- MyBatis-Plus 3.5.7
- Thymeleaf + Bootstrap 5（CDN）
- MySQL 8.0
- spring-security-crypto（仅用于 BCrypt 密码加密，未引入 spring-boot-starter-security）
- Lombok

## 构建与运行

```bash
# 编译
mvn -q compile

# 运行测试（使用独立测试库 course_selection_test）
mvn -q test

# 打包（跳过测试）
mvn -q package -DskipTests

# 启动（注意：项目路径含中文时不要用 mvn spring-boot:run，请用 java -jar）
java -jar target/course-selection-0.0.1-SNAPSHOT.jar
```

启动后访问：http://localhost:8080/login

## 默认账号

| 角色 | 用户名 | 密码 |
|---|---|---|
| 管理员 | admin | admin123 |
| 教师 | teacher | teacher123 |
| 学生 | student | student123 |
| 学生 | student2 | student123 |
| 学生 | student3 | student123 |

## 目录说明

```
src/main/java/com/example/selectcourse/
├── SelectCourseApplication.java
├── DataInitializer.java          # 首次启动初始化默认数据（幂等）
├── common/                       # 业务异常、全局异常、角色常量
├── config/                       # Web 配置、登录拦截器、MyBatis-Plus 分页插件
├── controller/                   # Auth / Student / Teacher / Admin 控制器
├── entity/                       # 数据库实体（Lombok @Data + @TableName）
├── mapper/                       # MyBatis-Plus Mapper（含乐观锁原生 SQL）
├── service/ + impl/              # 业务服务
└── util/                         # BCrypt、Session、绩点换算工具

src/main/resources/
├── application.yml
├── schema.sql                    # 7 张表 DDL
└── templates/                    # Thymeleaf 页面

src/test/java/com/example/selectcourse/
├── SelectionServiceTest.java     # 选课核心业务测试
└── WebAndInterceptorTest.java    # 登录鉴权与页面渲染冒烟测试
```

## 说明

- 选课/退课使用乐观锁原生 SQL 控制容量，保证并发下 `selected_count <= capacity`。
- 候补名单：容量满后自动进入 `WAITING`，有人退课后按 `create_time` 最早者转正为 `SELECTED`。
- 测试连接独立库 `course_selection_test`，不污染 `course_selection`。
