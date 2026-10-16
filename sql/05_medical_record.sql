USE pet_hospital;
GO

CREATE TABLE [medical_record] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [appointment_id] BIGINT NOT NULL,
  [pet_id] BIGINT NOT NULL,
  [doctor_id] BIGINT NOT NULL,
  [owner_id] BIGINT NOT NULL,
  [symptoms] NVARCHAR(500) NULL,
  [diagnosis] NVARCHAR(255) NOT NULL,
  [treatment] NVARCHAR(1000) NULL,
  [prescription] NVARCHAR(1000) NULL,
  [remark] NVARCHAR(500) NULL,
  [visit_time] DATETIME NULL,
  [archive_status] TINYINT NOT NULL DEFAULT 0,
  [archive_time] DATETIME NULL,
  [create_time] DATETIME NOT NULL DEFAULT GETDATE(),
  [update_time] DATETIME NOT NULL DEFAULT GETDATE(),
  [deleted] TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY ([id]),
  CONSTRAINT [fk_record_appointment] FOREIGN KEY ([appointment_id]) REFERENCES [appointment]([id]),
  CONSTRAINT [fk_record_pet] FOREIGN KEY ([pet_id]) REFERENCES [pet]([id]),
  CONSTRAINT [fk_record_doctor] FOREIGN KEY ([doctor_id]) REFERENCES [user]([id]),
  CONSTRAINT [fk_record_owner] FOREIGN KEY ([owner_id]) REFERENCES [user]([id])
);
GO