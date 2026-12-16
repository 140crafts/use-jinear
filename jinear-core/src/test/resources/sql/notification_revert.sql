SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM notification_event WHERE notification_event_id IN ('it-notification-read', 'it-notification-task-created', 'it-notification-task-closed', 'it-notification-message', 'it-notification-deleted', 'it-notification-member', 'it-notification-other-workspace');
SET REFERENTIAL_INTEGRITY TRUE;
