INSERT INTO project (project_id, workspace_id, name, tag, username, initialized_by, task_visibility, project_state, join_method, visibility, idate) VALUES ('it-project-prefetch-second', 'it-workspace', 'Second IT', 'sit', 'sit', 'it-account-owner', 0, 0, 'FROM_PROJECT_ADMIN', 'VISIBLE', TIMESTAMP '2099-01-01 10:00:00');

INSERT INTO project_member (project_member_id, account_id, project_id, workspace_id, role, idate) VALUES ('it-project-member-owner-in-prefetch-second', 'it-account-owner', 'it-project-prefetch-second', 'it-workspace', 0, TIMESTAMP '2099-01-01 10:00:00');
