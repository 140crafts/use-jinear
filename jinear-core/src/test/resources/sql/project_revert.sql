DELETE FROM project_member WHERE project_id IN ('it-project-private', 'it-project-open', 'it-project-archived');

DELETE FROM project WHERE project_id IN ('it-project-private', 'it-project-open', 'it-project-archived');

UPDATE workspace SET tier = 0 WHERE workspace_id = 'it-workspace-outsider';
