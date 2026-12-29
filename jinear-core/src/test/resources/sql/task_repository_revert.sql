SET REFERENTIAL_INTEGRITY FALSE;

DELETE FROM task_custom_field_option WHERE task_custom_field_option_id LIKE 'jpa-task-option-%';
DELETE FROM task_custom_field WHERE task_custom_field_id LIKE 'jpa-task-field-%';
DELETE FROM task_relation WHERE task_relation_id LIKE 'jpa-task-batch-%';
DELETE FROM task WHERE task_id LIKE 'jpa-task-batch-%';

DELETE FROM task_board_entry WHERE task_board_entry_id IN ('jpa-task-board-entry-open-1', 'jpa-task-board-entry-open-2');
DELETE FROM task_feed_item WHERE task_feed_item_id IN ('jpa-task-feed-item-1', 'jpa-task-feed-item-2', 'jpa-task-feed-item-removed', 'jpa-task-feed-item-other-feed');
DELETE FROM task_collaborator WHERE task_collaborator_id IN ('jpa-task-collaborator-open-2-owner', 'jpa-task-collaborator-open-2-member', 'jpa-task-collaborator-open-2-removed', 'jpa-task-collaborator-open-3-owner');
DELETE FROM task_subscription WHERE task_subscription_id IN ('jpa-task-subscription-owner', 'jpa-task-subscription-member', 'jpa-task-subscription-deleted-account', 'jpa-task-subscription-unsubscribed', 'jpa-task-subscription-no-permission', 'jpa-task-subscription-other-task');
DELETE FROM task WHERE task_id IN ('jpa-task-open-1', 'jpa-task-open-2', 'jpa-task-open-3', 'jpa-task-open-deleted', 'jpa-task-open-4', 'jpa-task-closed-owned-by-member', 'jpa-task-closed-assigned-to-member', 'jpa-task-closed-other');
DELETE FROM project_workflow_status WHERE project_workflow_status_id IN ('jpa-task-status-backlog', 'jpa-task-status-started', 'jpa-task-status-completed');
DELETE FROM feed WHERE feed_id IN ('jpa-task-feed', 'jpa-task-feed-other');
DELETE FROM project WHERE project_id IN ('jpa-task-project-open', 'jpa-task-project-closed');
DELETE FROM account_communication_permission WHERE account_communication_permission_id IN ('jpa-task-permission-owner', 'jpa-task-permission-member', 'jpa-task-permission-deleted', 'jpa-task-permission-unsubscribed', 'jpa-task-permission-no-permission');
DELETE FROM account WHERE account_id IN ('jpa-task-account-owner', 'jpa-task-account-member', 'jpa-task-account-deleted', 'jpa-task-account-unsubscribed', 'jpa-task-account-no-permission');

SET REFERENTIAL_INTEGRITY TRUE;
