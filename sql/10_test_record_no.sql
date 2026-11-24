USE pet_hospital;
GO

-- ============================================================
-- L9 / L10 验收测试数据（仅测试用，可随时删除）
-- 场景1：两个同名主人"张先生"（username 不同：owner_zhang_a / owner_zhang_b）
-- 场景2：两个同名宠物"旺财"（petId 不同），分属两个主人
-- 场景3：同一宠物当天 2 个预约、另一宠物 1 个预约、跨天 1 个预约
--   -> 用于验证病历号 P{petId}-{yyyyMMdd}-{序号} 与同名区分
-- 执行方式：sqlcmd -S localhost -U sa -P 123456 -C -i sql\10_test_record_no.sql
-- ============================================================

-- 1) 两个同名主人（real_name 都叫"张先生"，username 唯一标识不同）
IF NOT EXISTS (SELECT 1 FROM [user] WHERE username = 'owner_zhang_a')
    INSERT INTO [user] (username, password, real_name, phone, role)
    VALUES ('owner_zhang_a', '123', N'张先生', '13900000001', 'OWNER');
GO
IF NOT EXISTS (SELECT 1 FROM [user] WHERE username = 'owner_zhang_b')
    INSERT INTO [user] (username, password, real_name, phone, role)
    VALUES ('owner_zhang_b', '123', N'张先生', '13900000002', 'OWNER');
GO

-- 2) 两个同名宠物"旺财"，分属两位张先生
DECLARE @ownerA BIGINT = (SELECT id FROM [user] WHERE username = 'owner_zhang_a');
DECLARE @ownerB BIGINT = (SELECT id FROM [user] WHERE username = 'owner_zhang_b');
IF NOT EXISTS (SELECT 1 FROM pet WHERE name = N'旺财' AND owner_id = @ownerA)
    INSERT INTO pet (owner_id, name, species, breed) VALUES (@ownerA, N'旺财', N'狗', N'金毛');
IF NOT EXISTS (SELECT 1 FROM pet WHERE name = N'旺财' AND owner_id = @ownerB)
    INSERT INTO pet (owner_id, name, species, breed) VALUES (@ownerB, N'旺财', N'狗', N'泰迪');
GO

-- 3) 4 个已就诊预约（doctor_id=5 是 doctor 账号；status=1 表示已就诊）
--    注意：只建预约、不写病历，由网页录入时自动生成 record_no
--    appointment.id 是 IDENTITY 自增，不能显式插入，用 remark 做幂等判断
DECLARE @petA BIGINT = (SELECT TOP 1 id FROM pet WHERE name = N'旺财' AND owner_id = (SELECT id FROM [user] WHERE username='owner_zhang_a'));
DECLARE @petB BIGINT = (SELECT TOP 1 id FROM pet WHERE name = N'旺财' AND owner_id = (SELECT id FROM [user] WHERE username='owner_zhang_b'));
DECLARE @ua BIGINT = (SELECT id FROM [user] WHERE username = 'owner_zhang_a');
DECLARE @ub BIGINT = (SELECT id FROM [user] WHERE username = 'owner_zhang_b');
DECLARE @today DATE = CAST(GETDATE() AS DATE);

IF NOT EXISTS (SELECT 1 FROM appointment WHERE remark = N'验收：宠物A当天第1份')
    INSERT INTO appointment (pet_id, doctor_id, owner_id, schedule_id, appointment_date, time_slot, status, remark)
    VALUES (@petA, 5, @ua, 1, @today, N'09:00', 1, N'验收：宠物A当天第1份');
IF NOT EXISTS (SELECT 1 FROM appointment WHERE remark = N'验收：宠物A当天第2份')
    INSERT INTO appointment (pet_id, doctor_id, owner_id, schedule_id, appointment_date, time_slot, status, remark)
    VALUES (@petA, 5, @ua, 1, @today, N'10:00', 1, N'验收：宠物A当天第2份');
IF NOT EXISTS (SELECT 1 FROM appointment WHERE remark = N'验收：宠物B同名不同主')
    INSERT INTO appointment (pet_id, doctor_id, owner_id, schedule_id, appointment_date, time_slot, status, remark)
    VALUES (@petB, 5, @ub, 1, @today, N'11:00', 1, N'验收：宠物B同名不同主');
IF NOT EXISTS (SELECT 1 FROM appointment WHERE remark = N'验收：跨天序号重置')
    INSERT INTO appointment (pet_id, doctor_id, owner_id, schedule_id, appointment_date, time_slot, status, remark)
    VALUES (@petB, 5, @ub, 1, DATEADD(DAY, -1, @today), N'14:00', 1, N'验收：跨天序号重置');
GO

SELECT a.id, a.pet_id, p.name AS pet_name, a.owner_id, u.username, u.real_name, a.appointment_date, a.status, a.remark
FROM appointment a
LEFT JOIN pet p ON a.pet_id = p.id
LEFT JOIN [user] u ON a.owner_id = u.id
WHERE a.remark LIKE N'验收%'
ORDER BY a.id;
GO
