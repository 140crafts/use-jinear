DELETE FROM team_member WHERE team_id IN ('it-team-private', 'it-team-open', 'it-team-archived');

DELETE FROM team WHERE team_id IN ('it-team-private', 'it-team-open', 'it-team-archived');

UPDATE workspace SET tier = 0 WHERE workspace_id = 'it-workspace-outsider';
