INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, idate) VALUES ('01mentionedprojectmember00', 'mentioned@jinear.test', TRUE, FALSE, 'EN', CURRENT_TIMESTAMP);
INSERT INTO account_communication_permission (account_communication_permission_id, account_id, email, push_notification, idate) VALUES ('it-permission-mentioned', '01mentionedprojectmember00', FALSE, FALSE, CURRENT_TIMESTAMP);
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('it-username-mentioned', '01mentionedprojectmember00', 'ACCOUNT', 'mentioned', CURRENT_TIMESTAMP);
INSERT INTO workspace_member (workspace_member_id, account_id, workspace_id, role, idate) VALUES ('it-workspace-member-mentioned', '01mentionedprojectmember00', 'it-workspace', 'MEMBER', CURRENT_TIMESTAMP);

INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, idate) VALUES ('01mentionedoutsideproject0', 'noproject@jinear.test', TRUE, FALSE, 'EN', CURRENT_TIMESTAMP);
INSERT INTO account_communication_permission (account_communication_permission_id, account_id, email, push_notification, idate) VALUES ('it-permission-noproject', '01mentionedoutsideproject0', FALSE, FALSE, CURRENT_TIMESTAMP);
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('it-username-noproject', '01mentionedoutsideproject0', 'ACCOUNT', 'noproject', CURRENT_TIMESTAMP);
INSERT INTO workspace_member (workspace_member_id, account_id, workspace_id, role, idate) VALUES ('it-workspace-member-noproject', '01mentionedoutsideproject0', 'it-workspace', 'MEMBER', CURRENT_TIMESTAMP);

INSERT INTO project_member (project_member_id, account_id, project_id, workspace_id, role, idate) VALUES ('it-project-member-mentioned', '01mentionedprojectmember00', 'it-project', 'it-workspace', 1, CURRENT_TIMESTAMP);
