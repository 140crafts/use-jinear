INSERT INTO task (task_id, idate) VALUES ('jpa-tcr-task', TIMESTAMP '2026-01-01 08:00:00');
INSERT INTO task (task_id, idate) VALUES ('jpa-tcr-task-2', TIMESTAMP '2026-01-01 08:01:00');

INSERT INTO checklist (checklist_id, task_id, owner_id, title, idate) VALUES ('jpa-tcr-checklist', 'jpa-tcr-task', 'jpa-account', 'Launch', TIMESTAMP '2026-01-02 09:00:00');
INSERT INTO checklist (checklist_id, task_id, owner_id, title, idate) VALUES ('jpa-tcr-checklist-2', 'jpa-tcr-task', 'jpa-account', 'Launch Two', TIMESTAMP '2026-01-02 09:01:00');
INSERT INTO checklist (checklist_id, task_id, owner_id, title, idate, passive_id) VALUES ('jpa-tcr-deleted', 'jpa-tcr-task', 'jpa-account', 'Old', TIMESTAMP '2026-01-02 09:02:00', 'jpa-passive');
INSERT INTO checklist (checklist_id, task_id, owner_id, title, idate) VALUES ('jpa-tcr-other-task', 'jpa-tcr-task-2', 'jpa-account', 'Other', TIMESTAMP '2026-01-02 09:03:00');

INSERT INTO checklist_item (checklist_item_id, checklist_id, label, is_checked, idate) VALUES ('jpa-tcr-item-docs', 'jpa-tcr-checklist', 'Write docs', FALSE, TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO checklist_item (checklist_item_id, checklist_id, label, is_checked, idate) VALUES ('jpa-tcr-item-tests', 'jpa-tcr-checklist', 'Write tests', TRUE, TIMESTAMP '2026-01-02 10:01:00');
INSERT INTO checklist_item (checklist_item_id, checklist_id, label, is_checked, idate, passive_id) VALUES ('jpa-tcr-item-deleted', 'jpa-tcr-checklist', 'Old step', FALSE, TIMESTAMP '2026-01-02 10:02:00', 'jpa-passive');
