SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM task_custom_field_value WHERE task_custom_field_id IN ('it-duplicate-field-text', 'it-duplicate-field-tags', 'it-duplicate-field-required');
DELETE FROM task_custom_field_option WHERE task_custom_field_id = 'it-duplicate-field-tags';
DELETE FROM task_custom_field WHERE task_custom_field_id IN ('it-duplicate-field-text', 'it-duplicate-field-tags', 'it-duplicate-field-required');
DELETE FROM checklist_item WHERE checklist_id IN (SELECT checklist_id FROM checklist WHERE task_id IN (SELECT task_id FROM task WHERE workspace_id = 'it-workspace'));
DELETE FROM checklist WHERE task_id IN (SELECT task_id FROM task WHERE workspace_id = 'it-workspace');
DELETE FROM task_collaborator WHERE task_id IN (SELECT task_id FROM task WHERE workspace_id = 'it-workspace');
DELETE FROM rich_text WHERE related_object_id IN (SELECT task_id FROM task WHERE workspace_id = 'it-workspace');
SET REFERENTIAL_INTEGRITY TRUE;
