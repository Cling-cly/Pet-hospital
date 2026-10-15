USE pet_hospital;


GO
CREATE TABLE [user] (
    [id]          BIGINT         IDENTITY (1, 1) NOT NULL,
    [username]    NVARCHAR (50)  NOT NULL,
    [password]    NVARCHAR (100) NOT NULL,
    [real_name]   NVARCHAR (50)  NULL,
    [phone]       NVARCHAR (20)  NULL,
    [role]        NVARCHAR (20)  NOT NULL,
    [create_time] DATETIME       DEFAULT GETDATE(),
    PRIMARY KEY ([id]),
    CONSTRAINT [uk_username] UNIQUE ([username])
);