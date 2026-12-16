INSERT INTO task (task_id, idate) VALUES ('jpa-tcmr-task', TIMESTAMP '2026-01-01 08:00:00');
INSERT INTO task (task_id, idate) VALUES ('jpa-tcmr-task-2', TIMESTAMP '2026-01-01 08:01:00');

INSERT INTO comment (comment_id, task_id, owner_id, rich_text_id, idate) VALUES ('jpa-tcmr-first', 'jpa-tcmr-task', 'jpa-tcmr-owner', 'jpa-tcmr-rt-1', TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO comment (comment_id, task_id, owner_id, rich_text_id, quote_comment_id, idate) VALUES ('jpa-tcmr-second', 'jpa-tcmr-task', 'jpa-tcmr-member', 'jpa-tcmr-rt-2', 'jpa-tcmr-first', TIMESTAMP '2026-01-02 10:05:00');
INSERT INTO comment (comment_id, task_id, owner_id, rich_text_id, idate, passive_id) VALUES ('jpa-tcmr-deleted', 'jpa-tcmr-task', 'jpa-tcmr-owner', 'jpa-tcmr-rt-3', TIMESTAMP '2026-01-02 10:10:00', 'jpa-passive');
INSERT INTO comment (comment_id, task_id, owner_id, rich_text_id, idate) VALUES ('jpa-tcmr-other-task', 'jpa-tcmr-task-2', 'jpa-tcmr-owner', 'jpa-tcmr-rt-4', TIMESTAMP '2026-01-02 10:15:00');
