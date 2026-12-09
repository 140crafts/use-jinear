DELETE FROM checklist_item WHERE checklist_item_id LIKE 'jpa-tcr-%';
DELETE FROM checklist WHERE checklist_id LIKE 'jpa-tcr-%';
DELETE FROM task WHERE task_id IN ('jpa-tcr-task', 'jpa-tcr-task-2');
