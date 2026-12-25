SET REFERENTIAL_INTEGRITY FALSE;

INSERT INTO account (account_id, email, idate) VALUES ('jpa-tm-account-zeynep', 'zeynep@jpa.test', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO account (account_id, email, idate) VALUES ('jpa-tm-account-ali', 'ali@jpa.test', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO account (account_id, email, idate) VALUES ('jpa-tm-account-mert', 'mert@jpa.test', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO account (account_id, email, idate) VALUES ('jpa-tm-account-aaron', 'aaron@jpa.test', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('jpa-tm-username-zeynep', 'jpa-tm-account-zeynep', 'ACCOUNT', 'zeynep', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('jpa-tm-username-ali', 'jpa-tm-account-ali', 'ACCOUNT', 'ali', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('jpa-tm-username-mert', 'jpa-tm-account-mert', 'ACCOUNT', 'mert', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('jpa-tm-username-aaron', 'jpa-tm-account-aaron', 'ACCOUNT', 'aaron', TIMESTAMP '2026-01-01 09:00:00');

INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, idate) VALUES ('jpa-tm-team-a', 'jpa-tm-workspace-1', 'Team A', 'ta', 'jpa-tm-team-a-username', 0, 0, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, idate) VALUES ('jpa-tm-team-b', 'jpa-tm-workspace-1', 'Team B', 'tb', 'jpa-tm-team-b-username', 0, 0, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, idate) VALUES ('jpa-tm-team-c', 'jpa-tm-workspace-1', 'Team C', 'tc', 'jpa-tm-team-c-username', 0, 0, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, passive_id, idate) VALUES ('jpa-tm-team-removed', 'jpa-tm-workspace-1', 'Team Removed', 'tr', 'jpa-tm-team-removed-username', 0, 0, 'jpa-passive', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, idate) VALUES ('jpa-tm-team-other-workspace', 'jpa-tm-workspace-2', 'Team Other', 'to', 'jpa-tm-team-other-username', 0, 0, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, idate) VALUES ('jpa-tm-team-archived', 'jpa-tm-workspace-1', 'Team Archived', 'tar', 'jpa-tm-team-archived-username', 0, -1, TIMESTAMP '2026-01-01 09:00:00');

INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-1', 'jpa-tm-account-zeynep', 'jpa-tm-workspace-1', 'jpa-tm-team-b', 1, TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-2', 'jpa-tm-account-mert', 'jpa-tm-workspace-1', 'jpa-tm-team-a', 1, TIMESTAMP '2026-01-02 10:01:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-3', 'jpa-tm-account-ali', 'jpa-tm-workspace-1', 'jpa-tm-team-b', 1, TIMESTAMP '2026-01-02 10:02:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-4', 'jpa-tm-account-zeynep', 'jpa-tm-workspace-1', 'jpa-tm-team-a', 0, TIMESTAMP '2026-01-02 10:03:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, passive_id, idate) VALUES ('jpa-tm-membership-removed', 'jpa-tm-account-aaron', 'jpa-tm-workspace-1', 'jpa-tm-team-a', 1, 'jpa-passive', TIMESTAMP '2026-01-02 10:04:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-6', 'jpa-tm-account-ali', 'jpa-tm-workspace-1', 'jpa-tm-team-c', 2, TIMESTAMP '2026-01-02 10:05:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-other-workspace', 'jpa-tm-account-mert', 'jpa-tm-workspace-2', 'jpa-tm-team-other-workspace', 1, TIMESTAMP '2026-01-02 10:06:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-in-removed-team', 'jpa-tm-account-zeynep', 'jpa-tm-workspace-1', 'jpa-tm-team-removed', 1, TIMESTAMP '2026-01-02 10:07:00');
INSERT INTO project_member (project_member_id, account_id, workspace_id, project_id, role, idate) VALUES ('jpa-tm-membership-in-archived-team', 'jpa-tm-account-ali', 'jpa-tm-workspace-1', 'jpa-tm-team-archived', 1, TIMESTAMP '2026-01-02 10:08:00');
