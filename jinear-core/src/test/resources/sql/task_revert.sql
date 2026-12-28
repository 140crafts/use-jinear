SET REFERENTIAL_INTEGRITY FALSE;

DELETE FROM task_feed_item WHERE task_feed_item_id = 'it-task-feed-item';
DELETE FROM feed WHERE feed_id = 'it-task-feed';

DELETE FROM task_subscription WHERE task_subscription_id IN ('it-task-subscription-first-owner', 'it-task-subscription-first-member');

DELETE FROM task_relation WHERE task_relation_id IN ('it-task-relation-subtask', 'it-task-relation-hidden');

DELETE FROM task WHERE task_id IN ('it-task-first', 'it-task-second', 'it-task-subtask', 'it-task-completed', 'it-task-deleted', 'it-task-hidden-parent', 'it-task-hidden-child', 'it-task-private', 'it-task-outsider');

DELETE FROM topic_seq WHERE topic_seq_id = 9101;
DELETE FROM topic WHERE topic_id IN ('it-task-topic', 'it-task-topic-private');

DELETE FROM project_workflow_status WHERE project_workflow_status_id IN ('it-task-hidden-status-backlog', 'it-task-private-status-backlog');

DELETE FROM project_member WHERE project_member_id IN ('it-task-project-member-hidden-owner', 'it-task-project-member-hidden-member', 'it-task-project-member-private-owner');

DELETE FROM project WHERE project_id IN ('it-task-project-hidden', 'it-task-project-private');

SET REFERENTIAL_INTEGRITY TRUE;
