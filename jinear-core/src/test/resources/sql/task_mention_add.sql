INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, idate) VALUES ('01mentionedteammember00000', 'mentioned@jinear.test', TRUE, FALSE, 'EN', CURRENT_TIMESTAMP);
INSERT INTO account_communication_permission (account_communication_permission_id, account_id, email, push_notification, idate) VALUES ('it-permission-mentioned', '01mentionedteammember00000', FALSE, FALSE, CURRENT_TIMESTAMP);
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('it-username-mentioned', '01mentionedteammember00000', 'ACCOUNT', 'mentioned', CURRENT_TIMESTAMP);
INSERT INTO workspace_member (workspace_member_id, account_id, workspace_id, role, idate) VALUES ('it-workspace-member-mentioned', '01mentionedteammember00000', 'it-workspace', 'MEMBER', CURRENT_TIMESTAMP);

INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, idate) VALUES ('01mentionedoutsideteam0000', 'noteam@jinear.test', TRUE, FALSE, 'EN', CURRENT_TIMESTAMP);
INSERT INTO account_communication_permission (account_communication_permission_id, account_id, email, push_notification, idate) VALUES ('it-permission-noteam', '01mentionedoutsideteam0000', FALSE, FALSE, CURRENT_TIMESTAMP);
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('it-username-noteam', '01mentionedoutsideteam0000', 'ACCOUNT', 'noteam', CURRENT_TIMESTAMP);
INSERT INTO workspace_member (workspace_member_id, account_id, workspace_id, role, idate) VALUES ('it-workspace-member-noteam', '01mentionedoutsideteam0000', 'it-workspace', 'MEMBER', CURRENT_TIMESTAMP);

INSERT INTO project_member (project_member_id, account_id, project_id, workspace_id, role, idate) VALUES ('it-team-member-mentioned', '01mentionedteammember00000', 'it-team', 'it-workspace', 1, CURRENT_TIMESTAMP);
