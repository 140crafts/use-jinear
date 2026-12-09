DELETE FROM task_board_entry WHERE task_board_entry_id LIKE 'jpa-tber-%';
DELETE FROM task_board WHERE task_board_id IN ('jpa-tber-board', 'jpa-tber-board-2');
DELETE FROM task WHERE task_id LIKE 'jpa-tber-task-%';
