SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM reminder_job WHERE reminder_id IN (SELECT reminder_id FROM reminder WHERE related_object_id IN ('it-reminder-task', 'it-reminder-task-existing', 'it-reminder-task-bare', 'it-reminder-task-outsider', 'it-reminder-task-process'));
DELETE FROM task_reminder WHERE task_id IN ('it-reminder-task', 'it-reminder-task-existing', 'it-reminder-task-bare', 'it-reminder-task-outsider', 'it-reminder-task-process');
DELETE FROM reminder WHERE related_object_id IN ('it-reminder-task', 'it-reminder-task-existing', 'it-reminder-task-bare', 'it-reminder-task-outsider', 'it-reminder-task-process');
DELETE FROM task WHERE task_id IN ('it-reminder-task', 'it-reminder-task-existing', 'it-reminder-task-bare', 'it-reminder-task-outsider', 'it-reminder-task-process');
