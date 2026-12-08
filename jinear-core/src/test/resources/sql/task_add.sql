INSERT INTO team (team_id, workspace_id, name, tag, username, initialized_by, task_visibility, team_state, join_method, visibility, idate) VALUES ('it-task-team-hidden', 'it-workspace', 'Hidden Tasks', 'hid', 'hid', 'it-account-owner', 1, 0, 'FROM_TEAM_ADMIN', 'VISIBLE', CURRENT_TIMESTAMP);
INSERT INTO team (team_id, workspace_id, name, tag, username, initialized_by, task_visibility, team_state, join_method, visibility, idate) VALUES ('it-task-team-private', 'it-workspace', 'Private Tasks', 'prv', 'prv', 'it-account-owner', 0, 0, 'FROM_TEAM_ADMIN', 'VISIBLE', CURRENT_TIMESTAMP);

INSERT INTO team_member (team_member_id, account_id, team_id, workspace_id, role, idate) VALUES ('it-task-team-member-hidden-owner', 'it-account-owner', 'it-task-team-hidden', 'it-workspace', 0, CURRENT_TIMESTAMP);
INSERT INTO team_member (team_member_id, account_id, team_id, workspace_id, role, idate) VALUES ('it-task-team-member-hidden-member', 'it-account-member', 'it-task-team-hidden', 'it-workspace', 1, CURRENT_TIMESTAMP);
INSERT INTO team_member (team_member_id, account_id, team_id, workspace_id, role, idate) VALUES ('it-task-team-member-private-owner', 'it-account-owner', 'it-task-team-private', 'it-workspace', 0, CURRENT_TIMESTAMP);

INSERT INTO team_workflow_status (team_workflow_status_id, team_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('it-task-hidden-status-backlog', 'it-task-team-hidden', 'it-workspace', 'Backlog', 'BACKLOG', 0, CURRENT_TIMESTAMP);
INSERT INTO team_workflow_status (team_workflow_status_id, team_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('it-task-private-status-backlog', 'it-task-team-private', 'it-workspace', 'Backlog', 'BACKLOG', 0, CURRENT_TIMESTAMP);

INSERT INTO topic (topic_id, workspace_id, team_id, owner_id, name, tag, color, idate) VALUES ('it-task-topic', 'it-workspace', 'it-team', 'it-account-owner', 'Api', 'api', '1C7ED6', CURRENT_TIMESTAMP);
INSERT INTO topic (topic_id, workspace_id, team_id, owner_id, name, tag, color, idate) VALUES ('it-task-topic-private', 'it-workspace', 'it-task-team-private', 'it-account-owner', 'Ops', 'ops', '37B24D', CURRENT_TIMESTAMP);
INSERT INTO topic_seq (topic_seq_id, topic_id, seq, idate) VALUES (9101, 'it-task-topic', 1, CURRENT_TIMESTAMP);

INSERT INTO task (task_id, workspace_id, team_id, topic_id, owner_id, workflow_status_id, assigned_to, assigned_date, due_date, has_precise_assigned_date, has_precise_due_date, topic_tag_no, team_tag_no, title, idate) VALUES ('it-task-first', 'it-workspace', 'it-team', 'it-task-topic', 'it-account-owner', 'it-status-backlog', 'it-account-member', DATEADD('DAY', -5, CURRENT_TIMESTAMP), DATEADD('DAY', -2, CURRENT_TIMESTAMP), FALSE, FALSE, 1, 1, 'Write release notes', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO task (task_id, workspace_id, team_id, owner_id, workflow_status_id, due_date, has_precise_due_date, team_tag_no, title, idate) VALUES ('it-task-second', 'it-workspace', 'it-team', 'it-account-member', 'it-status-started', DATEADD('DAY', 1, CURRENT_TIMESTAMP), FALSE, 2, 'Fix login bug', TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO task (task_id, workspace_id, team_id, owner_id, workflow_status_id, team_tag_no, title, idate) VALUES ('it-task-subtask', 'it-workspace', 'it-team', 'it-account-owner', 'it-status-backlog', 3, 'Draft changelog', TIMESTAMP '2026-01-03 10:00:00');
INSERT INTO task (task_id, workspace_id, team_id, owner_id, workflow_status_id, due_date, has_precise_due_date, team_tag_no, title, idate) VALUES ('it-task-completed', 'it-workspace', 'it-team', 'it-account-owner', 'it-status-completed', DATEADD('DAY', -2, CURRENT_TIMESTAMP), FALSE, 4, 'Ship version one', TIMESTAMP '2026-01-04 10:00:00');
INSERT INTO task (task_id, workspace_id, team_id, owner_id, workflow_status_id, team_tag_no, title, idate, passive_id) VALUES ('it-task-deleted', 'it-workspace', 'it-team', 'it-account-owner', 'it-status-backlog', 5, 'Deleted task', TIMESTAMP '2026-01-05 10:00:00', 'it-task-passive-deleted');
INSERT INTO task (task_id, workspace_id, team_id, owner_id, workflow_status_id, team_tag_no, title, idate) VALUES ('it-task-hidden-parent', 'it-workspace', 'it-task-team-hidden', 'it-account-member', 'it-task-hidden-status-backlog', 1, 'Plan of member', TIMESTAMP '2026-01-06 10:00:00');
INSERT INTO task (task_id, workspace_id, team_id, owner_id, workflow_status_id, team_tag_no, title, idate) VALUES ('it-task-hidden-child', 'it-workspace', 'it-task-team-hidden', 'it-account-owner', 'it-task-hidden-status-backlog', 2, 'Secret of owner', TIMESTAMP '2026-01-07 10:00:00');
INSERT INTO task (task_id, workspace_id, team_id, owner_id, workflow_status_id, team_tag_no, title, idate) VALUES ('it-task-private', 'it-workspace', 'it-task-team-private', 'it-account-owner', 'it-task-private-status-backlog', 1, 'Private plan', TIMESTAMP '2026-01-08 10:00:00');
INSERT INTO task (task_id, workspace_id, team_id, owner_id, workflow_status_id, team_tag_no, title, idate) VALUES ('it-task-outsider', 'it-workspace-outsider', 'it-team-outsider', 'it-account-outsider', 'it-outsider-status-backlog', 1, 'Outsider task', TIMESTAMP '2026-01-09 10:00:00');

INSERT INTO task_relation (task_relation_id, task_id, related_task_id, relation_type, idate) VALUES ('it-task-relation-subtask', 'it-task-subtask', 'it-task-first', 'SUBTASK', TIMESTAMP '2026-01-03 11:00:00');
INSERT INTO task_relation (task_relation_id, task_id, related_task_id, relation_type, idate) VALUES ('it-task-relation-hidden', 'it-task-hidden-child', 'it-task-hidden-parent', 'SUBTASK', TIMESTAMP '2026-01-07 11:00:00');

INSERT INTO task_subscription (task_subscription_id, task_id, account_id, idate) VALUES ('it-task-subscription-first-owner', 'it-task-first', 'it-account-owner', CURRENT_TIMESTAMP);
INSERT INTO task_subscription (task_subscription_id, task_id, account_id, idate) VALUES ('it-task-subscription-first-member', 'it-task-first', 'it-account-member', CURRENT_TIMESTAMP);

INSERT INTO feed (feed_id, workspace_id, initialized_by, name, idate) VALUES ('it-task-feed', 'it-workspace', 'it-account-owner', 'Inbox', CURRENT_TIMESTAMP);
INSERT INTO task_feed_item (task_feed_item_id, task_id, feed_id, feed_item_id, idate) VALUES ('it-task-feed-item', 'it-task-first', 'it-task-feed', 'it-mail-1', CURRENT_TIMESTAMP);
