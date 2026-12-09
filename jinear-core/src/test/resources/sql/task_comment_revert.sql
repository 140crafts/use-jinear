SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM rich_text WHERE rich_text_id IN (SELECT rich_text_id FROM comment WHERE task_id IN ('it-comment-task', 'it-comment-other-task'));
DELETE FROM comment WHERE task_id IN ('it-comment-task', 'it-comment-other-task');
DELETE FROM task WHERE task_id IN ('it-comment-task', 'it-comment-other-task');
