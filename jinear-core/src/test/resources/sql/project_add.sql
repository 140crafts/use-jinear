UPDATE workspace SET tier = 1 WHERE workspace_id = 'it-workspace-outsider';

INSERT INTO project (project_id, workspace_id, name, tag, username, initialized_by, task_visibility, project_state, join_method, visibility, idate) VALUES ('it-project-private', 'it-workspace', 'Private IT', 'pit', 'pit', 'it-account-owner', 0, 0, 'FROM_PROJECT_ADMIN', 'VISIBLE', TIMESTAMP '2099-01-01 10:00:00');
INSERT INTO project (project_id, workspace_id, name, tag, username, initialized_by, task_visibility, project_state, join_method, visibility, idate) VALUES ('it-project-open', 'it-workspace', 'Open IT', 'oit', 'oit', 'it-account-owner', 0, 0, 'ON_DEMAND', 'VISIBLE', TIMESTAMP '2099-01-02 10:00:00');
INSERT INTO project (project_id, workspace_id, name, tag, username, initialized_by, task_visibility, project_state, join_method, visibility, idate) VALUES ('it-project-archived', 'it-workspace', 'Archived IT', 'ait', 'ait', 'it-account-owner', 0, -1, 'FROM_PROJECT_ADMIN', 'VISIBLE', TIMESTAMP '2099-01-03 10:00:00');

INSERT INTO project_member (project_member_id, account_id, project_id, workspace_id, role, idate) VALUES ('it-project-member-owner-in-private', 'it-account-owner', 'it-project-private', 'it-workspace', 0, CURRENT_TIMESTAMP);
INSERT INTO project_member (project_member_id, account_id, project_id, workspace_id, role, idate) VALUES ('it-project-member-owner-in-open', 'it-account-owner', 'it-project-open', 'it-workspace', 0, CURRENT_TIMESTAMP);
INSERT INTO project_member (project_member_id, account_id, project_id, workspace_id, role, idate) VALUES ('it-project-member-owner-in-archived', 'it-account-owner', 'it-project-archived', 'it-workspace', 0, CURRENT_TIMESTAMP);
