SET REFERENTIAL_INTEGRITY FALSE;

INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, idate) VALUES ('jpa-team-alpha', 'jpa-team-workspace-1', 'Alpha', 'al', 'alpha', 0, 0, TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, idate) VALUES ('jpa-team-beta', 'jpa-team-workspace-1', 'Beta', 'be', 'beta', 0, -1, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, passive_id, idate) VALUES ('jpa-team-gamma', 'jpa-team-workspace-1', 'Gamma', 'ga', 'gamma', 0, 0, 'jpa-passive', TIMESTAMP '2026-01-01 11:00:00');
INSERT INTO project (project_id, workspace_id, name, tag, username, task_visibility, project_state, idate) VALUES ('jpa-team-alpha-other', 'jpa-team-workspace-2', 'Alpha', 'al', 'alpha-other', 0, 0, TIMESTAMP '2026-01-01 12:00:00');
