DELETE FROM workspace_activity WHERE workspace_activity_id IN ('it-activity-member-join', 'it-activity-task-title', 'it-activity-private-team', 'it-activity-deleted', 'it-activity-outsider', 'it-activity-note-title', 'it-activity-board-title');

DELETE FROM project_member WHERE project_member_id = 'it-team-member-owner-in-activity-private';

DELETE FROM project WHERE project_id = 'it-team-activity-private';
