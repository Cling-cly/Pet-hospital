USE pet_hospital;
GO

-- L11: 已有数据库补 consult_type 列（新建库请用 05_medical_record.sql，那里已含本列）
-- 取值：TREATED(已治疗，默认) / CONSULT_ONLY(仅咨询未治疗) / REFERRAL(建议转院)
IF COL_LENGTH('medical_record', 'consult_type') IS NULL
BEGIN
    ALTER TABLE [medical_record] ADD [consult_type] NVARCHAR(20) NULL
        CONSTRAINT [DF_medical_record_consult_type] DEFAULT 'TREATED';
END
GO

-- 必须单独成批：ALTER 加的列同一个 batch 内不可见，否则报"列名无效" (Msg 207)
UPDATE [medical_record] SET [consult_type] = 'TREATED' WHERE [consult_type] IS NULL;
GO
