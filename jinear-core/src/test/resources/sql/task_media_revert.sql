SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM media WHERE related_object_id IN ('it-media-task', 'it-media-other-task');
DELETE FROM task WHERE task_id IN ('it-media-task', 'it-media-other-task');
