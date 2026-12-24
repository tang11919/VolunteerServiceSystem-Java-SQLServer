# 志愿者服务管理系统（Java + SQL Server）

课程设计项目：基于 Java Swing 桌面界面与 JDBC 的志愿者服务管理系统，数据库为 SQL Server。

## 功能模块

- 志愿者管理：录入、修改、删除志愿者，按编号/姓名/电话/特长模糊搜索
- 活动管理：发布、修改、删除志愿活动，展示所需人数、已报名人数、剩余名额与状态
- 报名管理：为活动选择志愿者报名、取消报名，显示报名进度与剩余名额
- 服务记录：登记服务时长与表现评价，支持增删改查

## 技术栈

Java 8+（Swing）、JDBC、SQL Server 2016+、Maven（可选）

## 目录结构

```
├─ sql/init.sql                 # 建库建表、触发器与演示数据
├─ src/main/java/com/volunteer
│  ├─ Main.java                 # 程序入口
│  ├─ db/DBUtil.java            # 数据库连接工具
│  ├─ model/                    # 实体类
│  ├─ dao/                      # 数据访问层
│  ├─ util/ValidationUtil.java  # 表单校验
│  └─ ui/                       # Swing 界面
├─ src/main/resources/db.properties   # 打包时随 class 输出的配置
├─ db.properties.example        # 配置模板（复制为 db.properties 后填写账号密码）
├─ pom.xml                      # Maven 构建配置
├─ init-db.bat                  # 数据库初始化脚本
└─ run.bat                      # 编译与运行脚本
```

## 运行步骤

1. 初始化数据库（Windows 身份验证，默认实例 localhost）：运行 `init-db.bat`
2. 复制 `db.properties.example` 为 `db.properties`，填入数据库账号与密码
3. 将 `mssql-jdbc-12.6.1.jre8.jar` 放入 `lib` 目录
4. 运行 `run.bat` 编译并启动，或使用 Maven：`mvn compile exec:java`

## 数据库说明

`sql/init.sql` 创建数据库 `VolunteerServiceDB` 与 4 张表（Volunteers、Activities、ActivityRegistrations、ServiceRecords），并建立主外键、唯一约束、检查约束和 4 个触发器（活动日期校验、所需人数校验、报名后维护已报名人数、取消报名后核减人数），首次执行会写入演示数据。脚本可重复执行，不会删除已有业务表。

## 说明

`db.properties` 含数据库账号密码，未纳入版本库；`lib` 下的 JDBC 驱动可由 `pom.xml` 中的依赖自动获取。
