INSERT INTO team (team_id, workspace_id, name, tag, username, initialized_by, task_visibility, team_state, join_method, visibility, idate) VALUES ('it-team-prefetch-second', 'it-workspace', 'Second IT', 'sit', 'sit', 'it-account-owner', 0, 0, 'FROM_TEAM_ADMIN', 'VISIBLE', TIMESTAMP '2099-01-01 10:00:00');

INSERT INTO team_member (team_member_id, account_id, team_id, workspace_id, role, idate) VALUES ('it-team-member-owner-in-prefetch-second', 'it-account-owner', 'it-team-prefetch-second', 'it-workspace', 0, TIMESTAMP '2099-01-01 10:00:00');
