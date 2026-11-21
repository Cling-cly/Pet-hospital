/* ============================================================
   测试数据基线脚本*/
USE pet_hospital;


GO
--医生账号 doc1 / 123
IF NOT EXISTS (SELECT 1
               FROM   [user]
               WHERE  username = 'doc1')
    INSERT  INTO [user] (
        [username],
        [password],
        [real_name],
        [phone],
        [role]
    )
    VALUES              ('doc1', '123', N'王医生', '13800000000', 'DOCTOR');

--宠物主人账号 owner1 / 123
IF NOT EXISTS (SELECT 1
               FROM   [user]
               WHERE  username = 'owner1')
    INSERT  INTO [user] (
        [username],
        [password],
        [real_name],
        [phone],
        [role]
    )
    VALUES              ('owner1', '123', N'李先生', '13900000000', 'OWNER');

--管理员账号 admin1 / 123456
IF NOT EXISTS (SELECT 1
               FROM   [user]
               WHERE  username = 'admin1')
    INSERT  INTO [user] (
        [username],
        [password],
        [real_name],
        [phone],
        [role]
    )
    VALUES              ('admin1', '123456', N'系统管理员', '13700000000', 'ADMIN');


GO
--宠物小白挂在 owner1 名下：owner_id 动态取 owner1 的实际 id
DECLARE @ownerId AS BIGINT = (SELECT id
                              FROM   [user]
                              WHERE  username = 'owner1');

IF @ownerId IS NOT NULL
   AND NOT EXISTS (SELECT 1
                   FROM   pet
                   WHERE  name = N'小白'
                          AND owner_id = @ownerId)
    INSERT  INTO [pet] (
        [owner_id],
        [name],
        [species],
        [breed],
        [age],
        [gender]
    )
    VALUES             (@ownerId, N'小白', N'猫', N'英短', 2, N'公');


GO
-- 执行完自查：确认账号与宠物归属
SELECT   id,
         username,
         real_name,
         role
FROM     [user]
ORDER BY id;

SELECT   id,
         name,
         owner_id
FROM     pet
ORDER BY id;