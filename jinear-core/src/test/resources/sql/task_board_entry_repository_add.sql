INSERT INTO task (task_id, idate) VALUES ('jpa-tber-task-1', TIMESTAMP '2026-01-01 08:00:00');
INSERT INTO task (task_id, idate) VALUES ('jpa-tber-task-2', TIMESTAMP '2026-01-01 08:01:00');
INSERT INTO task (task_id, idate) VALUES ('jpa-tber-task-3', TIMESTAMP '2026-01-01 08:02:00');
INSERT INTO task (task_id, idate) VALUES ('jpa-tber-task-4', TIMESTAMP '2026-01-01 08:03:00');

INSERT INTO task_board (task_board_id, workspace_id, project_id, owner_id, title, state, idate) VALUES ('jpa-tber-board', 'jpa-tber-workspace', 'jpa-tber-project', 'jpa-account', 'Board', 0, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO task_board (task_board_id, workspace_id, project_id, owner_id, title, state, idate) VALUES ('jpa-tber-board-2', 'jpa-tber-workspace', 'jpa-tber-project', 'jpa-account', 'Board Two', 0, TIMESTAMP '2026-01-01 09:01:00');

INSERT INTO task_board_entry (task_board_entry_id, task_board_id, task_id, "order", idate) VALUES ('jpa-tber-e0', 'jpa-tber-board', 'jpa-tber-task-1', 0, TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO task_board_entry (task_board_entry_id, task_board_id, task_id, "order", idate) VALUES ('jpa-tber-e1', 'jpa-tber-board', 'jpa-tber-task-2', 1, TIMESTAMP '2026-01-02 10:01:00');
INSERT INTO task_board_entry (task_board_entry_id, task_board_id, task_id, "order", idate) VALUES ('jpa-tber-e2', 'jpa-tber-board', 'jpa-tber-task-3', 2, TIMESTAMP '2026-01-02 10:02:00');
INSERT INTO task_board_entry (task_board_entry_id, task_board_id, task_id, "order", idate) VALUES ('jpa-tber-e3', 'jpa-tber-board', 'jpa-tber-task-4', 3, TIMESTAMP '2026-01-02 10:03:00');
INSERT INTO task_board_entry (task_board_entry_id, task_board_id, task_id, "order", idate, passive_id) VALUES ('jpa-tber-deleted', 'jpa-tber-board', 'jpa-tber-task-1', 9, TIMESTAMP '2026-01-02 10:04:00', 'jpa-passive');
INSERT INTO task_board_entry (task_board_entry_id, task_board_id, task_id, "order", idate) VALUES ('jpa-tber-other-board', 'jpa-tber-board-2', 'jpa-tber-task-2', 1, TIMESTAMP '2026-01-02 10:05:00');
