INSERT INTO workspace_member (workspace_member_id, account_id, workspace_id, role, idate) VALUES ('it-workspace-member-member-in-outsider', 'it-account-member', 'it-workspace-outsider', 'MEMBER', CURRENT_TIMESTAMP);

INSERT INTO team_member (team_member_id, account_id, team_id, workspace_id, role, idate) VALUES ('it-team-member-member-in-outsider', 'it-account-member', 'it-team-outsider', 'it-workspace-outsider', 1, CURRENT_TIMESTAMP);
