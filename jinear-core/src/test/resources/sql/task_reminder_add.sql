INSERT INTO task (task_id, workspace_id, project_id, owner_id, workflow_status_id, assigned_to, assigned_date, due_date, has_precise_assigned_date, has_precise_due_date, project_tag_no, title, idate) VALUES ('it-reminder-task', 'it-workspace', 'it-project', 'it-account-owner', 'it-status-not-started', 'it-account-member', DATEADD('DAY', 3, CURRENT_TIMESTAMP), DATEADD('DAY', 5, CURRENT_TIMESTAMP), FALSE, FALSE, 1, 'Plan reminders', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO task (task_id, workspace_id, project_id, owner_id, workflow_status_id, due_date, has_precise_due_date, project_tag_no, title, idate) VALUES ('it-reminder-task-existing', 'it-workspace', 'it-project', 'it-account-owner', 'it-status-not-started', DATEADD('DAY', 4, CURRENT_TIMESTAMP), FALSE, 2, 'Task with reminder', TIMESTAMP '2026-01-01 09:01:00');
INSERT INTO task (task_id, workspace_id, project_id, owner_id, workflow_status_id, project_tag_no, title, idate) VALUES ('it-reminder-task-bare', 'it-workspace', 'it-project', 'it-account-owner', 'it-status-not-started', 3, 'Task without dates', TIMESTAMP '2026-01-01 09:02:00');
INSERT INTO task (task_id, workspace_id, project_id, owner_id, workflow_status_id, project_tag_no, title, idate) VALUES ('it-reminder-task-outsider', 'it-workspace-outsider', 'it-project-outsider', 'it-account-outsider', 'it-outsider-status-backlog', 1, 'Outsider reminder task', TIMESTAMP '2026-01-01 09:03:00');
INSERT INTO task (task_id, workspace_id, project_id, owner_id, workflow_status_id, project_tag_no, title, idate) VALUES ('it-reminder-task-process', 'it-workspace', 'it-project', 'it-account-owner', 'it-status-not-started', 4, 'Task of due reminders', TIMESTAMP '2026-01-01 09:04:00');

INSERT INTO reminder (reminder_id, owner_id, related_object_id, "type", repeat_type, idate) VALUES ('it-reminder-existing', 'it-account-owner', 'it-reminder-task-existing', 0, 0, TIMESTAMP '2026-01-02 09:00:00');
INSERT INTO task_reminder (task_reminder_id, task_id, reminder_id, task_reminder_type, idate) VALUES ('it-task-reminder-existing', 'it-reminder-task-existing', 'it-reminder-existing', 1, TIMESTAMP '2026-01-02 09:00:00');
INSERT INTO reminder_job (reminder_job_id, reminder_id, "date", status, idate) VALUES ('it-reminder-job-existing-later', 'it-reminder-existing', DATEADD('DAY', 4, CURRENT_TIMESTAMP), 0, TIMESTAMP '2026-01-02 09:00:00');
INSERT INTO reminder_job (reminder_job_id, reminder_id, "date", status, idate) VALUES ('it-reminder-job-existing-sooner', 'it-reminder-existing', DATEADD('DAY', 2, CURRENT_TIMESTAMP), 0, TIMESTAMP '2026-01-02 09:01:00');
INSERT INTO reminder_job (reminder_job_id, reminder_id, "date", status, idate) VALUES ('it-reminder-job-existing-done', 'it-reminder-existing', DATEADD('DAY', -2, CURRENT_TIMESTAMP), 1, TIMESTAMP '2026-01-02 09:02:00');

INSERT INTO reminder (reminder_id, owner_id, related_object_id, "type", repeat_type, idate, passive_id) VALUES ('it-reminder-deleted', 'it-account-owner', 'it-reminder-task-existing', 0, 0, TIMESTAMP '2026-01-02 09:10:00', 'it-reminder-passive');
INSERT INTO task_reminder (task_reminder_id, task_id, reminder_id, task_reminder_type, idate, passive_id) VALUES ('it-task-reminder-deleted', 'it-reminder-task-existing', 'it-reminder-deleted', 2, TIMESTAMP '2026-01-02 09:10:00', 'it-reminder-passive');

INSERT INTO reminder (reminder_id, owner_id, related_object_id, "type", repeat_type, idate) VALUES ('it-reminder-outsider', 'it-account-outsider', 'it-reminder-task-outsider', 0, 0, TIMESTAMP '2026-01-02 09:20:00');
INSERT INTO task_reminder (task_reminder_id, task_id, reminder_id, task_reminder_type, idate) VALUES ('it-task-reminder-outsider', 'it-reminder-task-outsider', 'it-reminder-outsider', 1, TIMESTAMP '2026-01-02 09:20:00');
INSERT INTO reminder_job (reminder_job_id, reminder_id, "date", status, idate) VALUES ('it-reminder-job-outsider', 'it-reminder-outsider', DATEADD('DAY', 6, CURRENT_TIMESTAMP), 0, TIMESTAMP '2026-01-02 09:20:00');

INSERT INTO reminder (reminder_id, owner_id, related_object_id, "type", repeat_type, idate) VALUES ('it-reminder-once', 'it-account-owner', 'it-reminder-task-process', 0, 0, TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO task_reminder (task_reminder_id, task_id, reminder_id, task_reminder_type, idate) VALUES ('it-task-reminder-once', 'it-reminder-task-process', 'it-reminder-once', 2, TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO reminder_job (reminder_job_id, reminder_id, "date", status, idate) VALUES ('it-reminder-job-once', 'it-reminder-once', DATEADD('MINUTE', -30, CURRENT_TIMESTAMP), 0, TIMESTAMP '2026-01-02 10:00:00');

INSERT INTO reminder (reminder_id, owner_id, related_object_id, "type", repeat_type, idate) VALUES ('it-reminder-daily', 'it-account-owner', 'it-reminder-task-process', 0, 2, TIMESTAMP '2026-01-02 10:10:00');
INSERT INTO task_reminder (task_reminder_id, task_id, reminder_id, task_reminder_type, idate) VALUES ('it-task-reminder-daily', 'it-reminder-task-process', 'it-reminder-daily', 2, TIMESTAMP '2026-01-02 10:10:00');
INSERT INTO reminder_job (reminder_job_id, reminder_id, "date", status, idate) VALUES ('it-reminder-job-daily', 'it-reminder-daily', DATEADD('MINUTE', -30, CURRENT_TIMESTAMP), 0, TIMESTAMP '2026-01-02 10:10:00');

INSERT INTO reminder (reminder_id, owner_id, related_object_id, "type", repeat_type, idate) VALUES ('it-reminder-orphan', 'it-account-owner', 'it-reminder-task-process', 0, 0, TIMESTAMP '2026-01-02 10:20:00');
INSERT INTO reminder_job (reminder_job_id, reminder_id, "date", status, idate) VALUES ('it-reminder-job-orphan', 'it-reminder-orphan', DATEADD('MINUTE', -30, CURRENT_TIMESTAMP), 0, TIMESTAMP '2026-01-02 10:20:00');

INSERT INTO reminder (reminder_id, owner_id, related_object_id, "type", repeat_type, idate) VALUES ('it-reminder-far', 'it-account-owner', 'it-reminder-task-process', 0, 0, TIMESTAMP '2026-01-02 10:30:00');
INSERT INTO task_reminder (task_reminder_id, task_id, reminder_id, task_reminder_type, idate) VALUES ('it-task-reminder-far', 'it-reminder-task-process', 'it-reminder-far', 2, TIMESTAMP '2026-01-02 10:30:00');
INSERT INTO reminder_job (reminder_job_id, reminder_id, "date", status, idate) VALUES ('it-reminder-job-far', 'it-reminder-far', DATEADD('DAY', 2, CURRENT_TIMESTAMP), 0, TIMESTAMP '2026-01-02 10:30:00');
