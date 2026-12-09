INSERT INTO reminder (reminder_id, owner_id, related_object_id, "type", repeat_type, idate) VALUES ('jpa-rr-reminder-a', 'jpa-rr-owner', 'jpa-rr-task', 0, 2, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO reminder (reminder_id, owner_id, related_object_id, "type", repeat_type, idate) VALUES ('jpa-rr-reminder-b', 'jpa-rr-owner', 'jpa-rr-task-2', 0, 0, TIMESTAMP '2026-01-01 09:01:00');
INSERT INTO reminder (reminder_id, owner_id, related_object_id, "type", repeat_type, idate, passive_id) VALUES ('jpa-rr-reminder-old', 'jpa-rr-owner', 'jpa-rr-task-3', 0, 0, TIMESTAMP '2026-01-01 09:02:00', 'jpa-rr-passive');
INSERT INTO reminder (reminder_id, owner_id, related_object_id, "type", repeat_type, idate) VALUES ('jpa-rr-reminder-other', 'jpa-rr-other-owner', 'jpa-rr-task-4', 0, 0, TIMESTAMP '2026-01-01 09:03:00');

INSERT INTO reminder_job (reminder_job_id, reminder_id, "date", status, idate) VALUES ('jpa-rr-job-a-late', 'jpa-rr-reminder-a', TIMESTAMP '2026-03-05 09:00:00', 0, TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO reminder_job (reminder_job_id, reminder_id, "date", status, idate) VALUES ('jpa-rr-job-a-early', 'jpa-rr-reminder-a', TIMESTAMP '2026-03-01 09:00:00', 0, TIMESTAMP '2026-01-01 10:01:00');
INSERT INTO reminder_job (reminder_job_id, reminder_id, "date", status, idate) VALUES ('jpa-rr-job-a-done', 'jpa-rr-reminder-a', TIMESTAMP '2026-02-01 09:00:00', 1, TIMESTAMP '2026-01-01 10:02:00');
INSERT INTO reminder_job (reminder_job_id, reminder_id, "date", status, idate, passive_id) VALUES ('jpa-rr-job-a-passive', 'jpa-rr-reminder-a', TIMESTAMP '2026-02-15 09:00:00', 0, TIMESTAMP '2026-01-01 10:03:00', 'jpa-rr-passive');
INSERT INTO reminder_job (reminder_job_id, reminder_id, "date", status, idate) VALUES ('jpa-rr-job-b-pending', 'jpa-rr-reminder-b', TIMESTAMP '2026-03-02 09:00:00', 0, TIMESTAMP '2026-01-01 10:04:00');
INSERT INTO reminder_job (reminder_job_id, reminder_id, "date", status, idate) VALUES ('jpa-rr-job-b-failed', 'jpa-rr-reminder-b', TIMESTAMP '2026-03-03 09:00:00', -2, TIMESTAMP '2026-01-01 10:05:00');
INSERT INTO reminder_job (reminder_job_id, reminder_id, "date", status, idate) VALUES ('jpa-rr-job-other', 'jpa-rr-reminder-other', TIMESTAMP '2026-03-01 09:00:00', 0, TIMESTAMP '2026-01-01 10:06:00');

INSERT INTO task_reminder (task_reminder_id, task_id, reminder_id, task_reminder_type, idate) VALUES ('jpa-rr-tr-assigned', 'jpa-rr-task', 'jpa-rr-reminder-a', 0, TIMESTAMP '2026-01-01 11:01:00');
INSERT INTO task_reminder (task_reminder_id, task_id, reminder_id, task_reminder_type, idate) VALUES ('jpa-rr-tr-due', 'jpa-rr-task', 'jpa-rr-reminder-b', 1, TIMESTAMP '2026-01-01 11:00:00');
INSERT INTO task_reminder (task_reminder_id, task_id, reminder_id, task_reminder_type, idate, passive_id) VALUES ('jpa-rr-tr-old', 'jpa-rr-task', 'jpa-rr-reminder-old', 2, TIMESTAMP '2026-01-01 11:02:00', 'jpa-rr-passive');
INSERT INTO task_reminder (task_reminder_id, task_id, reminder_id, task_reminder_type, idate) VALUES ('jpa-rr-tr-other', 'jpa-rr-task-4', 'jpa-rr-reminder-other', 1, TIMESTAMP '2026-01-01 11:03:00');
