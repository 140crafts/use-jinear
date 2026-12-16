SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM task_reminder WHERE task_reminder_id LIKE 'jpa-rr-%';
DELETE FROM reminder_job WHERE reminder_job_id LIKE 'jpa-rr-%';
DELETE FROM reminder WHERE reminder_id LIKE 'jpa-rr-%';
SET REFERENTIAL_INTEGRITY TRUE;
