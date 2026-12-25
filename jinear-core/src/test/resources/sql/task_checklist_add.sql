INSERT INTO task (task_id, workspace_id, project_id, owner_id, workflow_status_id, project_tag_no, title, idate) VALUES ('it-checklist-task', 'it-workspace', 'it-project', 'it-account-owner', 'it-status-not-started', 1, 'Prepare launch', TIMESTAMP '2026-01-01 09:00:00');

INSERT INTO checklist (checklist_id, task_id, owner_id, title, idate) VALUES ('it-checklist', 'it-checklist-task', 'it-account-owner', 'Launch steps', TIMESTAMP '2026-01-02 09:00:00');
INSERT INTO checklist (checklist_id, task_id, owner_id, title, idate, passive_id) VALUES ('it-checklist-deleted', 'it-checklist-task', 'it-account-owner', 'Old steps', TIMESTAMP '2026-01-02 09:30:00', 'it-checklist-passive');

INSERT INTO checklist_item (checklist_item_id, checklist_id, label, is_checked, idate) VALUES ('it-checklist-item-docs', 'it-checklist', 'Write docs', FALSE, TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO checklist_item (checklist_item_id, checklist_id, label, is_checked, idate) VALUES ('it-checklist-item-tests', 'it-checklist', 'Write tests', TRUE, TIMESTAMP '2026-01-02 10:01:00');
