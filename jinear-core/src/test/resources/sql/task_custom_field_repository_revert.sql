SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM task_custom_field_value WHERE task_id IN ('jpa-cfr-task', 'jpa-cfr-task-2');
DELETE FROM task_custom_field_option WHERE task_custom_field_id IN (SELECT task_custom_field_id FROM task_custom_field WHERE workspace_id IN ('jpa-cfr-workspace', 'jpa-cfr-workspace-2'));
DELETE FROM task_custom_field WHERE workspace_id IN ('jpa-cfr-workspace', 'jpa-cfr-workspace-2');
DELETE FROM task WHERE task_id IN ('jpa-cfr-task', 'jpa-cfr-task-2');
SET REFERENTIAL_INTEGRITY TRUE;
