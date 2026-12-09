SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM task_custom_field_value WHERE task_id = 'jpa-cfo-task';
DELETE FROM task_custom_field_option WHERE task_custom_field_id IN (SELECT task_custom_field_id FROM task_custom_field WHERE workspace_id = 'jpa-cfo-workspace');
DELETE FROM task_custom_field WHERE workspace_id = 'jpa-cfo-workspace';
DELETE FROM task WHERE task_id = 'jpa-cfo-task';
SET REFERENTIAL_INTEGRITY TRUE;
