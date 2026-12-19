INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, idate) VALUES ('it-account-unconfirmed', 'unconfirmed@jinear.test', FALSE, FALSE, 'EN', CURRENT_TIMESTAMP);
INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, idate) VALUES ('it-account-generated', 'generated@jinear.test', TRUE, FALSE, 'EN', CURRENT_TIMESTAMP);

INSERT INTO account_role (account_role_id, account_id, role, idate) VALUES (9100, 'it-account-unconfirmed', 'USER', CURRENT_TIMESTAMP);
INSERT INTO account_role (account_role_id, account_id, role, idate) VALUES (9101, 'it-account-generated', 'USER', CURRENT_TIMESTAMP);

INSERT INTO account_password (account_password_id, account_id, auto_generated, change_required, password, idate) VALUES ('it-password-unconfirmed', 'it-account-unconfirmed', FALSE, FALSE, '$2a$10$snb0hZYbw7oBdlCkFx6DNe338jWtIxHVpOspFVTgJy5M6oEFkv9wK', CURRENT_TIMESTAMP);
INSERT INTO account_password (account_password_id, account_id, auto_generated, change_required, password, idate) VALUES ('it-password-generated', 'it-account-generated', TRUE, TRUE, '$2a$10$snb0hZYbw7oBdlCkFx6DNe338jWtIxHVpOspFVTgJy5M6oEFkv9wK', CURRENT_TIMESTAMP);

INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('it-username-unconfirmed', 'it-account-unconfirmed', 'ACCOUNT', 'unconfirmed', CURRENT_TIMESTAMP);
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('it-username-generated', 'it-account-generated', 'ACCOUNT', 'generated', CURRENT_TIMESTAMP);
