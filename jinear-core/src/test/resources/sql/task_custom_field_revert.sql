SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM task_custom_field_value WHERE task_id = 'it-cf-task';
DELETE FROM task_custom_field_option WHERE task_custom_field_id IN (SELECT task_custom_field_id FROM task_custom_field WHERE workspace_id IN ('it-workspace', 'it-workspace-outsider'));
DELETE FROM task_custom_field WHERE workspace_id IN ('it-workspace', 'it-workspace-outsider');
DELETE FROM task WHERE task_id = 'it-cf-task';
DELETE FROM project WHERE project_id = 'it-cf-project-design';
