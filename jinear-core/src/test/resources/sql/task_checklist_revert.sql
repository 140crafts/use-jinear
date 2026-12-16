SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM checklist_item WHERE checklist_id IN (SELECT checklist_id FROM checklist WHERE task_id = 'it-checklist-task');
DELETE FROM checklist WHERE task_id = 'it-checklist-task';
DELETE FROM task WHERE task_id = 'it-checklist-task';
