SET REFERENTIAL_INTEGRITY FALSE;

INSERT INTO team_workflow_status (team_workflow_status_id, team_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('jpa-tws-backlog-2', 'jpa-tws-team-1', 'jpa-tws-workspace', 'Backlog two', 'BACKLOG', 2, TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO team_workflow_status (team_workflow_status_id, team_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('jpa-tws-backlog-1', 'jpa-tws-team-1', 'jpa-tws-workspace', 'Backlog one', 'BACKLOG', 1, TIMESTAMP '2026-01-01 10:01:00');
INSERT INTO team_workflow_status (team_workflow_status_id, team_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('jpa-tws-started-3', 'jpa-tws-team-1', 'jpa-tws-workspace', 'Started three', 'STARTED', 3, TIMESTAMP '2026-01-01 10:02:00');
INSERT INTO team_workflow_status (team_workflow_status_id, team_id, workspace_id, name, workflow_state_group, "order", passive_id, idate) VALUES ('jpa-tws-backlog-removed', 'jpa-tws-team-1', 'jpa-tws-workspace', 'Backlog removed', 'BACKLOG', 5, 'jpa-passive', TIMESTAMP '2026-01-01 10:03:00');
INSERT INTO team_workflow_status (team_workflow_status_id, team_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('jpa-tws-other-team', 'jpa-tws-team-2', 'jpa-tws-workspace', 'Other team', 'BACKLOG', 9, TIMESTAMP '2026-01-01 10:04:00');
