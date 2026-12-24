/*
  志愿者服务管理系统 - SQL Server 初始化脚本
  适用：SQL Server 2016 及以上版本
  执行方式：sqlcmd -E -S localhost -i sql\init.sql
  说明：脚本可重复执行，不会删除已有业务表。
*/

IF DB_ID(N'VolunteerServiceDB') IS NULL
BEGIN
    CREATE DATABASE [VolunteerServiceDB];
END;
GO

USE [VolunteerServiceDB];
GO

/* 创建供 JDBC 使用的 SQL 登录账号；如已存在则统一密码 */
IF SUSER_ID(N'volunteer_app') IS NULL
BEGIN
    CREATE LOGIN [volunteer_app]
        WITH PASSWORD = N'Volunteer@2026',
             CHECK_POLICY = ON,
             DEFAULT_DATABASE = [VolunteerServiceDB];
END;
ELSE
BEGIN
    ALTER LOGIN [volunteer_app] WITH PASSWORD = N'Volunteer@2026';
END;
GO

IF USER_ID(N'volunteer_app') IS NULL
BEGIN
    CREATE USER [volunteer_app] FOR LOGIN [volunteer_app];
END;

ALTER ROLE [db_owner] ADD MEMBER [volunteer_app];
GO

/* 志愿者信息表 */
IF OBJECT_ID(N'dbo.Volunteers', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Volunteers
    (
        VolunteerID  INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_Volunteers PRIMARY KEY,
        VolunteerNo  NVARCHAR(32)  NOT NULL,
        Name         NVARCHAR(50)  NOT NULL,
        Phone        NVARCHAR(30)  NOT NULL,
        Specialty    NVARCHAR(200) NULL,
        CreatedAt    DATETIME2(0)  NOT NULL CONSTRAINT DF_Volunteers_CreatedAt DEFAULT (SYSDATETIME()),
        UpdatedAt    DATETIME2(0)  NULL,
        CONSTRAINT UQ_Volunteers_VolunteerNo UNIQUE (VolunteerNo),
        CONSTRAINT CK_Volunteers_Name CHECK (LEN(LTRIM(RTRIM(Name))) > 0),
        CONSTRAINT CK_Volunteers_Phone CHECK (LEN(LTRIM(RTRIM(Phone))) >= 6)
    );
END;
GO

/* 志愿活动表；RegisteredCount 由报名触发器维护 */
IF OBJECT_ID(N'dbo.Activities', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Activities
    (
        ActivityID       INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_Activities PRIMARY KEY,
        Theme            NVARCHAR(120) NOT NULL,
        StartTime        DATETIME2(0)  NOT NULL,
        Location         NVARCHAR(200) NOT NULL,
        RequiredPeople   INT           NOT NULL,
        RegisteredCount  INT           NOT NULL CONSTRAINT DF_Activities_RegisteredCount DEFAULT (0),
        CreatedAt        DATETIME2(0)  NOT NULL CONSTRAINT DF_Activities_CreatedAt DEFAULT (SYSDATETIME()),
        UpdatedAt        DATETIME2(0)  NULL,
        CONSTRAINT CK_Activities_RequiredPeople CHECK (RequiredPeople > 0),
        CONSTRAINT CK_Activities_RegisteredCount_NonNegative CHECK (RegisteredCount >= 0),
        CONSTRAINT CK_Activities_Location CHECK (LEN(LTRIM(RTRIM(Location))) > 0),
        CONSTRAINT CK_Activities_Theme CHECK (LEN(LTRIM(RTRIM(Theme))) > 0)
    );
END;
GO

/* 活动报名表 */
IF OBJECT_ID(N'dbo.ActivityRegistrations', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.ActivityRegistrations
    (
        RegistrationID INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_ActivityRegistrations PRIMARY KEY,
        ActivityID     INT NOT NULL,
        VolunteerID    INT NOT NULL,
        RegisteredAt   DATETIME2(0) NOT NULL CONSTRAINT DF_ActivityRegistrations_RegisteredAt DEFAULT (SYSDATETIME()),
        CONSTRAINT UQ_Registration_Activity_Volunteer UNIQUE (ActivityID, VolunteerID),
        CONSTRAINT FK_Registration_Activity
            FOREIGN KEY (ActivityID) REFERENCES dbo.Activities(ActivityID) ON DELETE CASCADE,
        CONSTRAINT FK_Registration_Volunteer
            FOREIGN KEY (VolunteerID) REFERENCES dbo.Volunteers(VolunteerID) ON DELETE CASCADE
    );

    CREATE INDEX IX_Registration_ActivityID ON dbo.ActivityRegistrations(ActivityID);
    CREATE INDEX IX_Registration_VolunteerID ON dbo.ActivityRegistrations(VolunteerID);
END;
GO

/* 服务记录表 */
IF OBJECT_ID(N'dbo.ServiceRecords', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.ServiceRecords
    (
        RecordID            INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_ServiceRecords PRIMARY KEY,
        ActivityID          INT NOT NULL,
        VolunteerID         INT NOT NULL,
        ServiceHours        DECIMAL(6,1) NOT NULL,
        PerformanceEvaluation NVARCHAR(500) NOT NULL,
        RecordedAt          DATETIME2(0) NOT NULL CONSTRAINT DF_ServiceRecords_RecordedAt DEFAULT (SYSDATETIME()),
        CONSTRAINT CK_ServiceRecords_Hours CHECK (ServiceHours >= 0.5),
        CONSTRAINT CK_ServiceRecords_Evaluation
            CHECK (LEN(LTRIM(RTRIM(PerformanceEvaluation))) > 0),
        CONSTRAINT FK_ServiceRecord_Activity
            FOREIGN KEY (ActivityID) REFERENCES dbo.Activities(ActivityID) ON DELETE CASCADE,
        CONSTRAINT FK_ServiceRecord_Volunteer
            FOREIGN KEY (VolunteerID) REFERENCES dbo.Volunteers(VolunteerID) ON DELETE CASCADE
    );

    CREATE INDEX IX_ServiceRecords_ActivityID ON dbo.ServiceRecords(ActivityID);
    CREATE INDEX IX_ServiceRecords_VolunteerID ON dbo.ServiceRecords(VolunteerID);
END;
GO

/* 活动日期约束：新增或修改活动时间时，日期不得早于当前日期 */
CREATE OR ALTER TRIGGER dbo.trg_Activities_CheckStartTime
ON dbo.Activities
AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    IF UPDATE(StartTime) AND EXISTS
    (
        SELECT 1
        FROM inserted i
        WHERE CAST(i.StartTime AS date) < CAST(SYSDATETIME() AS date)
    )
    BEGIN
        ROLLBACK TRANSACTION;
        THROW 50001, N'活动时间不能早于当前日期。', 1;
    END;
END;
GO

/* 修改所需人数时，不允许下调到当前报名人数之下 */
CREATE OR ALTER TRIGGER dbo.trg_Activities_CheckRequiredPeople
ON dbo.Activities
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    IF UPDATE(RequiredPeople) AND EXISTS
    (
        SELECT 1
        FROM inserted i
        WHERE i.RegisteredCount > i.RequiredPeople
    )
    BEGIN
        ROLLBACK TRANSACTION;
        THROW 50011, N'所需人数不能小于当前已报名人数。', 1;
    END;
END;
GO

/* 报名后维护已报名人数，并在超额时给出固定提示 */
CREATE OR ALTER TRIGGER dbo.trg_Registrations_AfterInsert
ON dbo.ActivityRegistrations
AFTER INSERT
AS
BEGIN
    SET NOCOUNT ON;

    UPDATE a
    SET RegisteredCount = a.RegisteredCount + x.AddedCount
    FROM dbo.Activities a
    INNER JOIN
    (
        SELECT ActivityID, COUNT(*) AS AddedCount
        FROM inserted
        GROUP BY ActivityID
    ) x ON x.ActivityID = a.ActivityID;

    IF EXISTS
    (
        SELECT 1
        FROM dbo.Activities a
        INNER JOIN inserted i ON i.ActivityID = a.ActivityID
        WHERE a.RegisteredCount > a.RequiredPeople
    )
    BEGIN
        ROLLBACK TRANSACTION;
        THROW 50010, N'名额已满', 1;
    END;
END;
GO

/* 取消报名后核减人数；活动已被级联删除时影响 0 行，不阻止删除 */
CREATE OR ALTER TRIGGER dbo.trg_Registrations_AfterDelete
ON dbo.ActivityRegistrations
AFTER DELETE
AS
BEGIN
    SET NOCOUNT ON;

    UPDATE a
    SET RegisteredCount =
        CASE
            WHEN a.RegisteredCount - x.RemovedCount < 0 THEN 0
            ELSE a.RegisteredCount - x.RemovedCount
        END
    FROM dbo.Activities a
    INNER JOIN
    (
        SELECT ActivityID, COUNT(*) AS RemovedCount
        FROM deleted
        GROUP BY ActivityID
    ) x ON x.ActivityID = a.ActivityID;
END;
GO

/* 首次初始化时写入演示数据；活动日期动态生成，始终满足日期约束 */
IF NOT EXISTS (SELECT 1 FROM dbo.Volunteers)
BEGIN
    INSERT INTO dbo.Volunteers(VolunteerNo, Name, Phone, Specialty)
    VALUES
        (N'V001', N'张伟', N'13800000001', N'急救、沟通协调'),
        (N'V002', N'李娜', N'13800000002', N'教育培训、英语口语'),
        (N'V003', N'王强', N'13800000003', N'水电维修、搬运组织'),
        (N'V004', N'赵敏', N'13800000004', N'文案策划、摄影记录');
END;
GO

IF NOT EXISTS (SELECT 1 FROM dbo.Activities)
BEGIN
    INSERT INTO dbo.Activities(Theme, StartTime, Location, RequiredPeople)
    VALUES
        (N'社区环保清洁', DATEADD(DAY, 3, SYSDATETIME()), N'阳光社区中心广场', 5),
        (N'敬老院陪伴服务', DATEADD(DAY, 7, SYSDATETIME()), N'康宁敬老院', 4),
        (N'图书馆整理志愿活动', DATEADD(DAY, 0, SYSDATETIME()), N'市图书馆一楼', 3);

    INSERT INTO dbo.ActivityRegistrations(ActivityID, VolunteerID)
    SELECT a.ActivityID, v.VolunteerID
    FROM dbo.Activities a
    CROSS JOIN dbo.Volunteers v
    WHERE a.Theme = N'社区环保清洁'
      AND v.VolunteerNo IN (N'V001', N'V003');

    INSERT INTO dbo.ActivityRegistrations(ActivityID, VolunteerID)
    SELECT a.ActivityID, v.VolunteerID
    FROM dbo.Activities a
    CROSS JOIN dbo.Volunteers v
    WHERE a.Theme = N'图书馆整理志愿活动'
      AND v.VolunteerNo IN (N'V002', N'V004');

    INSERT INTO dbo.ServiceRecords(ActivityID, VolunteerID, ServiceHours, PerformanceEvaluation)
    SELECT a.ActivityID, v.VolunteerID, 3.0, N'工作认真，整理规范，主动帮助老年读者。'
    FROM dbo.Activities a
    CROSS JOIN dbo.Volunteers v
    WHERE a.Theme = N'图书馆整理志愿活动'
      AND v.VolunteerNo = N'V002';
END;
GO
