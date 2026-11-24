USE pet_hospital;
GO

-- 筛选索引要求 QUOTED_IDENTIFIER 为 ON（sqlcmd 默认是 OFF，不显式设置会报 1934）
SET QUOTED_IDENTIFIER ON;
GO

-- L9: 已有数据库补 record_no 列（新建库请用 05_medical_record.sql，那里已含本列）
IF COL_LENGTH('medical_record', 'record_no') IS NULL
BEGIN
    ALTER TABLE [medical_record] ADD [record_no] NVARCHAR(50) NULL;
END
GO

-- 唯一索引是防并发重号的兜底，必须有；过滤条件兼容老数据 NULL
-- 若库由 05_medical_record.sql 建立，同名 UNIQUE 约束已存在，此处自动跳过
IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = 'uk_record_no' AND object_id = OBJECT_ID('medical_record')
)
BEGIN
    CREATE UNIQUE INDEX [uk_record_no] ON [medical_record]([record_no]) WHERE [record_no] IS NOT NULL;
END
GO
