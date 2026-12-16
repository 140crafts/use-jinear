INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, idate) VALUES ('it-account-admin', 'admin@jinear.test', TRUE, FALSE, 'EN', CURRENT_TIMESTAMP);
INSERT INTO account_role (account_role_id, account_id, role, idate) VALUES (9300, 'it-account-admin', 'ADMIN', CURRENT_TIMESTAMP);
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('it-username-admin', 'it-account-admin', 'ACCOUNT', 'admin', CURRENT_TIMESTAMP);
