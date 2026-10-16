USE pet_hospital;
GO

CREATE TABLE [appointment] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [pet_id] BIGINT NOT NULL,
  [doctor_id] BIGINT NOT NULL,
  [owner_id] BIGINT NOT NULL,
  [schedule_id] BIGINT NOT NULL,
  [appointment_date] DATE NOT NULL,
  [time_slot] NVARCHAR(20) NOT NULL,
  [status] TINYINT NOT NULL DEFAULT 0,
  [remark] NVARCHAR(255) NULL,
  [create_time] DATETIME NOT NULL DEFAULT GETDATE(),
  [update_time] DATETIME NULL,
  PRIMARY KEY ([id])
);
GO