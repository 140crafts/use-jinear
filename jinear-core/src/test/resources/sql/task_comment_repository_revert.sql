DELETE FROM comment WHERE comment_id LIKE 'jpa-tcmr-%';
DELETE FROM task WHERE task_id IN ('jpa-tcmr-task', 'jpa-tcmr-task-2');
