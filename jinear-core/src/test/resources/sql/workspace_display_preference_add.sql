INSERT INTO workspace_member (workspace_member_id, account_id, workspace_id, role, idate) VALUES ('it-workspace-member-member-in-outsider', 'it-account-member', 'it-workspace-outsider', 'MEMBER', CURRENT_TIMESTAMP);

INSERT INTO project_member (project_member_id, account_id, project_id, workspace_id, role, idate) VALUES ('it-project-member-member-in-outsider', 'it-account-member', 'it-project-outsider', 'it-workspace-outsider', 1, CURRENT_TIMESTAMP);
