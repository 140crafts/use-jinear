SET REFERENTIAL_INTEGRITY FALSE;

INSERT INTO account (account_id, email, idate) VALUES ('jpa-tm-account-zeynep', 'zeynep@jpa.test', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO account (account_id, email, idate) VALUES ('jpa-tm-account-ali', 'ali@jpa.test', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO account (account_id, email, idate) VALUES ('jpa-tm-account-mert', 'mert@jpa.test', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO account (account_id, email, idate) VALUES ('jpa-tm-account-aaron', 'aaron@jpa.test', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('jpa-tm-username-zeynep', 'jpa-tm-account-zeynep', 'ACCOUNT', 'zeynep', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('jpa-tm-username-ali', 'jpa-tm-account-ali', 'ACCOUNT', 'ali', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('jpa-tm-username-mert', 'jpa-tm-account-mert', 'ACCOUNT', 'mert', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('jpa-tm-username-aaron', 'jpa-tm-account-aaron', 'ACCOUNT', 'aaron', TIMESTAMP '2026-01-01 09:00:00');

INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, idate) VALUES ('jpa-tm-project-a', 'jpa-tm-workspace-1', 'Project A', 'ta', 'jpa-tm-project-a-username', 0, 0, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, idate) VALUES ('jpa-tm-project-b', 'jpa-tm-workspace-1', 'Project B', 'tb', 'jpa-tm-project-b-username', 0, 0, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, idate) VALUES ('jpa-tm-project-c', 'jpa-tm-workspace-1', 'Project C', 'tc', 'jpa-tm-project-c-username', 0, 0, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, passive_id, idate) VALUES ('jpa-tm-project-removed', 'jpa-tm-workspace-1', 'Project Removed', 'tr', 'jpa-tm-project-removed-username', 0, 0, 'jpa-passive', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, idate) VALUES ('jpa-tm-project-other-workspace', 'jpa-tm-workspace-2', 'Project Other', 'to', 'jpa-tm-project-other-username', 0, 0, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, idate) VALUES ('jpa-tm-project-archived', 'jpa-tm-workspace-1', 'Project Archived', 'tar', 'jpa-tm-project-archived-username', 0, -1, TIMESTAMP '2026-01-01 09:00:00');

INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-1', 'jpa-tm-account-zeynep', 'jpa-tm-workspace-1', 'jpa-tm-project-b', 1, TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-2', 'jpa-tm-account-mert', 'jpa-tm-workspace-1', 'jpa-tm-project-a', 1, TIMESTAMP '2026-01-02 10:01:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-3', 'jpa-tm-account-ali', 'jpa-tm-workspace-1', 'jpa-tm-project-b', 1, TIMESTAMP '2026-01-02 10:02:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-4', 'jpa-tm-account-zeynep', 'jpa-tm-workspace-1', 'jpa-tm-project-a', 0, TIMESTAMP '2026-01-02 10:03:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, passive_id, idate) VALUES ('jpa-tm-membership-removed', 'jpa-tm-account-aaron', 'jpa-tm-workspace-1', 'jpa-tm-project-a', 1, 'jpa-passive', TIMESTAMP '2026-01-02 10:04:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-6', 'jpa-tm-account-ali', 'jpa-tm-workspace-1', 'jpa-tm-project-c', 2, TIMESTAMP '2026-01-02 10:05:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-other-workspace', 'jpa-tm-account-mert', 'jpa-tm-workspace-2', 'jpa-tm-project-other-workspace', 1, TIMESTAMP '2026-01-02 10:06:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-in-removed-project', 'jpa-tm-account-zeynep', 'jpa-tm-workspace-1', 'jpa-tm-project-removed', 1, TIMESTAMP '2026-01-02 10:07:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-in-archived-project', 'jpa-tm-account-ali', 'jpa-tm-workspace-1', 'jpa-tm-project-archived', 1, TIMESTAMP '2026-01-02 10:08:00');
