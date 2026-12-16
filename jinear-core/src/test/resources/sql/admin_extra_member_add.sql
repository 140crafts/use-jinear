INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, idate) VALUES ('it-account-extra', 'extra@jinear.test', TRUE, FALSE, 'EN', CURRENT_TIMESTAMP);
INSERT INTO account_role (account_role_id, account_id, role, idate) VALUES (9301, 'it-account-extra', 'USER', CURRENT_TIMESTAMP);
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('it-username-extra', 'it-account-extra', 'ACCOUNT', 'extra', CURRENT_TIMESTAMP);
INSERT INTO workspace_member (workspace_member_id, account_id, workspace_id, role, idate) VALUES ('it-workspace-member-extra', 'it-account-extra', 'it-workspace', 'MEMBER', CURRENT_TIMESTAMP);
