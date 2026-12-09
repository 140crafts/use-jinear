SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM task WHERE task_id IN ('it-task-planning', 'it-task-review', 'it-task-later', 'it-task-undated', 'it-task-outsider');
DELETE FROM calendar_share_key WHERE calendar_share_key_id IN ('it-calendar-share-key-owner', 'it-calendar-share-key-former-member');
DELETE FROM calendar_member WHERE calendar_member_id IN ('it-calendar-member-owner', 'it-calendar-member-member', 'it-calendar-member-outsider');
DELETE FROM calendar WHERE calendar_id IN ('it-calendar-owner', 'it-calendar-member', 'it-calendar-outsider');
SET REFERENTIAL_INTEGRITY TRUE;
