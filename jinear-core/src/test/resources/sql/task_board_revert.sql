SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM task_board_entry WHERE task_board_entry_id IN ('it-board-entry-docs', 'it-board-entry-api', 'it-board-entry-release', 'it-board-entry-closed');
DELETE FROM task_board WHERE task_board_id IN ('it-board-sprint', 'it-board-roadmap', 'it-board-closed', 'it-board-deleted', 'it-board-outsider');
DELETE FROM task WHERE task_id IN ('it-board-task-docs', 'it-board-task-api', 'it-board-task-release', 'it-board-task-free');
