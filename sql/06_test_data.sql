INSERT INTO [user]([username],[password],[real_name],[phone],[role])
VALUES('doc1','123','王医生','13800000000','DOCTOR');

INSERT INTO [user]([username],[password],[real_name],[phone],[role])
VALUES('owner1','123','李先生','13900000000','OWNER');

INSERT INTO [pet]([owner_id],[name],[species],[breed],[age],[gender])
VALUES(2,'小白','猫','英短',2,'公');

SELECT * FROM [user];   -- 记下 doc1 和 owner1 的 id
SELECT * FROM [pet];    -- 记下宠物的 id
