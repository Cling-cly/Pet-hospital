USE pet_hospital;


GO
CREATE TABLE [pet] (
    [id]          BIGINT         IDENTITY (1, 1) NOT NULL,
    [owner_id]    BIGINT         NOT NULL,
    [name]        NVARCHAR (50)  NOT NULL,
    [species]     NVARCHAR (30)  NULL,
    [breed]       NVARCHAR (50)  NULL,
    [age]         INT            NULL,
    [gender]      NCHAR (1)      NULL,
    [allergy]     NVARCHAR (255) NULL,
    [weight]      DECIMAL (5, 2) NULL,
    [create_time] DATETIME       DEFAULT GETDATE(),
    PRIMARY KEY ([id]),
    CONSTRAINT [fk_pet_owner] FOREIGN KEY ([owner_id]) REFERENCES [user] ([id])
);