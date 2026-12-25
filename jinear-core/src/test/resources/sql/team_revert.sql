DELETE FROM project_member WHERE project_id IN ('it-team-private', 'it-team-open', 'it-team-archived');

DELETE FROM project WHERE project_id IN ('it-team-private', 'it-team-open', 'it-team-archived');

UPDATE workspace SET tier = 0 WHERE workspace_id = 'it-workspace-outsider';
