USE pet_hospital;
GO

CREATE TABLE [doctor_schedule] (
  [id] BIGINT IDENTITY(1,1) NOT NULL,
  [doctor_id] BIGINT NOT NULL,
  [schedule_date] DATE NOT NULL,
  [time_slot] NVARCHAR(20) NOT NULL,
  [total_num] INT NOT NULL,
  [booked_num] INT NOT NULL DEFAULT 0,
  [status] TINYINT NOT NULL DEFAULT 1,
  [create_time] DATETIME NOT NULL DEFAULT GETDATE(),
  [update_time] DATETIME NULL,
  PRIMARY KEY ([id]),
  CONSTRAINT [uk_doctor_date_slot] UNIQUE ([doctor_id], [schedule_date], [time_slot])
);
GO