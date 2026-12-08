SET REFERENTIAL_INTEGRITY FALSE;

INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, time_zone, idate) VALUES ('jpa-task-account-owner', 'owner@jpa.test', TRUE, FALSE, 'EN', 'Europe/Istanbul', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, time_zone, idate) VALUES ('jpa-task-account-member', 'member@jpa.test', TRUE, FALSE, 'TR', 'UTC', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, idate, passive_id) VALUES ('jpa-task-account-deleted', 'deleted@jpa.test', TRUE, FALSE, 'EN', TIMESTAMP '2026-01-01 09:00:00', 'jpa-passive');
INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, idate) VALUES ('jpa-task-account-unsubscribed', 'unsubscribed@jpa.test', TRUE, FALSE, 'EN', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, idate) VALUES ('jpa-task-account-no-permission', 'no-permission@jpa.test', TRUE, FALSE, 'EN', TIMESTAMP '2026-01-01 09:00:00');

INSERT INTO account_communication_permission (account_communication_permission_id, account_id, email, push_notification, idate) VALUES ('jpa-task-permission-owner', 'jpa-task-account-owner', TRUE, FALSE, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO account_communication_permission (account_communication_permission_id, account_id, email, push_notification, idate) VALUES ('jpa-task-permission-member', 'jpa-task-account-member', FALSE, TRUE, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO account_communication_permission (account_communication_permission_id, account_id, email, push_notification, idate) VALUES ('jpa-task-permission-deleted', 'jpa-task-account-deleted', TRUE, TRUE, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO account_communication_permission (account_communication_permission_id, account_id, email, push_notification, idate) VALUES ('jpa-task-permission-unsubscribed', 'jpa-task-account-unsubscribed', TRUE, TRUE, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO account_communication_permission (account_communication_permission_id, account_id, email, push_notification, idate, passive_id) VALUES ('jpa-task-permission-no-permission', 'jpa-task-account-no-permission', TRUE, TRUE, TIMESTAMP '2026-01-01 09:00:00', 'jpa-passive');

INSERT INTO team (team_id, workspace_id, name, tag, username, initialized_by, task_visibility, team_state, join_method, visibility, idate) VALUES ('jpa-task-team-open', 'jpa-task-workspace', 'Open', 'opn', 'opn', 'jpa-task-account-owner', 0, 0, 'FROM_TEAM_ADMIN', 'VISIBLE', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO team (team_id, workspace_id, name, tag, username, initialized_by, task_visibility, team_state, join_method, visibility, idate) VALUES ('jpa-task-team-closed', 'jpa-task-workspace', 'Closed', 'cls', 'cls', 'jpa-task-account-owner', 1, 0, 'FROM_TEAM_ADMIN', 'VISIBLE', TIMESTAMP '2026-01-01 09:00:00');

INSERT INTO feed (feed_id, workspace_id, initialized_by, name, idate) VALUES ('jpa-task-feed', 'jpa-task-workspace', 'jpa-task-account-owner', 'Inbox', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO feed (feed_id, workspace_id, initialized_by, name, idate) VALUES ('jpa-task-feed-other', 'jpa-task-workspace', 'jpa-task-account-owner', 'Other inbox', TIMESTAMP '2026-01-01 09:00:00');

INSERT INTO team_workflow_status (team_workflow_status_id, team_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('jpa-task-status-backlog', 'jpa-task-team-open', 'jpa-task-workspace', 'Backlog', 'BACKLOG', 0, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO team_workflow_status (team_workflow_status_id, team_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('jpa-task-status-started', 'jpa-task-team-open', 'jpa-task-workspace', 'Started', 'STARTED', 1, TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO team_workflow_status (team_workflow_status_id, team_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('jpa-task-status-completed', 'jpa-task-team-open', 'jpa-task-workspace', 'Completed', 'COMPLETED', 2, TIMESTAMP '2026-01-01 09:00:00');

INSERT INTO task (task_id, workspace_id, team_id, owner_id, workflow_status_id, assigned_to, due_date, team_tag_no, title, project_id, milestone_id, idate) VALUES ('jpa-task-open-1', 'jpa-task-workspace', 'jpa-task-team-open', 'jpa-task-account-owner', 'jpa-task-status-backlog', 'jpa-task-account-member', TIMESTAMP '2026-01-07 12:00:00', 1, 'Open one', 'jpa-task-project', 'jpa-task-milestone', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO task (task_id, workspace_id, team_id, owner_id, workflow_status_id, assigned_date, due_date, team_tag_no, title, project_id, milestone_id, idate) VALUES ('jpa-task-open-2', 'jpa-task-workspace', 'jpa-task-team-open', 'jpa-task-account-member', 'jpa-task-status-started', TIMESTAMP '2026-01-05 12:00:00', TIMESTAMP '2026-01-20 12:00:00', 2, 'Open two', 'jpa-task-project', 'jpa-task-milestone', TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO task (task_id, workspace_id, team_id, owner_id, workflow_status_id, due_date, team_tag_no, title, idate) VALUES ('jpa-task-open-3', 'jpa-task-workspace', 'jpa-task-team-open', 'jpa-task-account-owner', 'jpa-task-status-completed', TIMESTAMP '2026-01-08 12:00:00', 3, 'Open three', TIMESTAMP '2026-01-03 10:00:00');
INSERT INTO task (task_id, workspace_id, team_id, owner_id, workflow_status_id, due_date, team_tag_no, title, project_id, milestone_id, idate, passive_id) VALUES ('jpa-task-open-deleted', 'jpa-task-workspace', 'jpa-task-team-open', 'jpa-task-account-owner', 'jpa-task-status-backlog', TIMESTAMP '2026-01-06 12:00:00', 5, 'Open deleted', 'jpa-task-project-deleted', 'jpa-task-milestone', TIMESTAMP '2026-01-04 10:00:00', 'jpa-passive');
INSERT INTO task (task_id, workspace_id, team_id, owner_id, workflow_status_id, team_tag_no, title, idate) VALUES ('jpa-task-open-4', 'jpa-task-workspace', 'jpa-task-team-open', 'jpa-task-account-owner', 'jpa-task-status-backlog', 4, 'Open four', TIMESTAMP '2026-01-08 10:00:00');
INSERT INTO task (task_id, workspace_id, team_id, owner_id, team_tag_no, title, idate) VALUES ('jpa-task-closed-owned-by-member', 'jpa-task-workspace', 'jpa-task-team-closed', 'jpa-task-account-member', 1, 'Closed owned by member', TIMESTAMP '2026-01-05 10:00:00');
INSERT INTO task (task_id, workspace_id, team_id, owner_id, assigned_to, team_tag_no, title, idate) VALUES ('jpa-task-closed-assigned-to-member', 'jpa-task-workspace', 'jpa-task-team-closed', 'jpa-task-account-owner', 'jpa-task-account-member', 2, 'Closed assigned to member', TIMESTAMP '2026-01-06 10:00:00');
INSERT INTO task (task_id, workspace_id, team_id, owner_id, assigned_to, team_tag_no, title, idate) VALUES ('jpa-task-closed-other', 'jpa-task-workspace', 'jpa-task-team-closed', 'jpa-task-account-owner', 'jpa-task-account-owner', 3, 'Closed of others', TIMESTAMP '2026-01-07 10:00:00');

INSERT INTO task_subscription (task_subscription_id, task_id, account_id, idate) VALUES ('jpa-task-subscription-owner', 'jpa-task-open-1', 'jpa-task-account-owner', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO task_subscription (task_subscription_id, task_id, account_id, idate) VALUES ('jpa-task-subscription-member', 'jpa-task-open-1', 'jpa-task-account-member', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO task_subscription (task_subscription_id, task_id, account_id, idate) VALUES ('jpa-task-subscription-deleted-account', 'jpa-task-open-1', 'jpa-task-account-deleted', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO task_subscription (task_subscription_id, task_id, account_id, idate, passive_id) VALUES ('jpa-task-subscription-unsubscribed', 'jpa-task-open-1', 'jpa-task-account-unsubscribed', TIMESTAMP '2026-01-01 10:00:00', 'jpa-passive');
INSERT INTO task_subscription (task_subscription_id, task_id, account_id, idate) VALUES ('jpa-task-subscription-no-permission', 'jpa-task-open-1', 'jpa-task-account-no-permission', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO task_subscription (task_subscription_id, task_id, account_id, idate) VALUES ('jpa-task-subscription-other-task', 'jpa-task-open-2', 'jpa-task-account-owner', TIMESTAMP '2026-01-01 10:00:00');

INSERT INTO task_collaborator (task_collaborator_id, task_id, account_id, idate) VALUES ('jpa-task-collaborator-open-2-owner', 'jpa-task-open-2', 'jpa-task-account-owner', TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO task_collaborator (task_collaborator_id, task_id, account_id, idate) VALUES ('jpa-task-collaborator-open-2-member', 'jpa-task-open-2', 'jpa-task-account-member', TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO task_collaborator (task_collaborator_id, task_id, account_id, idate, passive_id) VALUES ('jpa-task-collaborator-open-2-removed', 'jpa-task-open-2', 'jpa-task-account-unsubscribed', TIMESTAMP '2026-01-02 10:00:00', 'jpa-passive-old');
INSERT INTO task_collaborator (task_collaborator_id, task_id, account_id, idate) VALUES ('jpa-task-collaborator-open-3-owner', 'jpa-task-open-3', 'jpa-task-account-owner', TIMESTAMP '2026-01-03 10:00:00');

INSERT INTO task_feed_item (task_feed_item_id, task_id, feed_id, feed_item_id, idate) VALUES ('jpa-task-feed-item-1', 'jpa-task-open-1', 'jpa-task-feed', 'jpa-feed-item-1', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO task_feed_item (task_feed_item_id, task_id, feed_id, feed_item_id, idate) VALUES ('jpa-task-feed-item-2', 'jpa-task-open-2', 'jpa-task-feed', 'jpa-feed-item-2', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO task_feed_item (task_feed_item_id, task_id, feed_id, feed_item_id, idate, passive_id) VALUES ('jpa-task-feed-item-removed', 'jpa-task-open-1', 'jpa-task-feed', 'jpa-feed-item-3', TIMESTAMP '2026-01-01 10:00:00', 'jpa-passive-old');
INSERT INTO task_feed_item (task_feed_item_id, task_id, feed_id, feed_item_id, idate) VALUES ('jpa-task-feed-item-other-feed', 'jpa-task-open-1', 'jpa-task-feed-other', 'jpa-feed-item-4', TIMESTAMP '2026-01-01 10:00:00');

INSERT INTO task_board_entry (task_board_entry_id, task_board_id, task_id, "order", idate) VALUES ('jpa-task-board-entry-open-1', 'jpa-task-board', 'jpa-task-open-1', 1, TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO task_board_entry (task_board_entry_id, task_board_id, task_id, "order", idate) VALUES ('jpa-task-board-entry-open-2', 'jpa-task-board', 'jpa-task-open-2', 0, TIMESTAMP '2026-01-02 10:00:00');

INSERT INTO task (task_id, title, idate) SELECT 'jpa-task-batch-task-on-page-' || "X", 'Title of jpa-task-batch-task-on-page-' || "X", TIMESTAMP '2026-01-01 10:00:00' FROM SYSTEM_RANGE(0, 49);
INSERT INTO task (task_id, title, idate) SELECT 'jpa-task-batch-parent-' || "X", 'Title of jpa-task-batch-parent-' || "X", TIMESTAMP '2026-01-01 10:00:00' FROM SYSTEM_RANGE(0, 49);
INSERT INTO task (task_id, title, idate) SELECT 'jpa-task-batch-subtask-' || "X", 'Title of jpa-task-batch-subtask-' || "X", TIMESTAMP '2026-01-01 10:00:00' FROM SYSTEM_RANGE(0, 49);
INSERT INTO task_relation (task_relation_id, task_id, related_task_id, relation_type, idate) SELECT 'jpa-task-batch-parent-relation-' || "X", 'jpa-task-batch-task-on-page-' || "X", 'jpa-task-batch-parent-' || "X", 'SUBTASK', TIMESTAMP '2026-01-01 10:00:00' FROM SYSTEM_RANGE(0, 49);
INSERT INTO task_relation (task_relation_id, task_id, related_task_id, relation_type, idate) SELECT 'jpa-task-batch-subtask-relation-' || "X", 'jpa-task-batch-subtask-' || "X", 'jpa-task-batch-task-on-page-' || "X", 'SUBTASK', TIMESTAMP '2026-01-01 10:00:00' FROM SYSTEM_RANGE(0, 49);
INSERT INTO task_relation (task_relation_id, task_id, related_task_id, relation_type, idate) VALUES ('jpa-task-batch-later-parent-relation', 'jpa-task-batch-task-on-page-1', 'jpa-task-batch-parent-0', 'SUBTASK', TIMESTAMP '2026-01-01 11:00:00');
INSERT INTO task_relation (task_relation_id, task_id, related_task_id, relation_type, idate) VALUES ('jpa-task-batch-earlier-parent-relation', 'jpa-task-batch-task-on-page-1', 'jpa-task-batch-parent-2', 'SUBTASK', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO task_relation (task_relation_id, task_id, related_task_id, relation_type, idate, passive_id) VALUES ('jpa-task-batch-removed-parent-relation', 'jpa-task-batch-task-on-page-1', 'jpa-task-batch-parent-3', 'SUBTASK', TIMESTAMP '2026-01-01 10:00:00', 'jpa-passive');

SET REFERENTIAL_INTEGRITY TRUE;
