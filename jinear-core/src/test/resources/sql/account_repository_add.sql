INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, time_zone, idate) VALUES ('jpa-auth-account-old', 'old@jinear.test', FALSE, FALSE, 'EN', 'UTC', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, time_zone, idate) VALUES ('jpa-auth-account-middle', 'middle@jinear.test', TRUE, FALSE, 'EN', 'UTC', TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, time_zone, idate) VALUES ('jpa-auth-account-new', 'new@jinear.test', TRUE, FALSE, 'EN', 'UTC', TIMESTAMP '2026-01-03 10:00:00');
INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, time_zone, idate) VALUES ('jpa-auth-account-ghost', 'ghost@jinear.test', TRUE, TRUE, 'EN', 'UTC', TIMESTAMP '2026-01-04 10:00:00');
INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, time_zone, passive_id, idate) VALUES ('jpa-auth-account-passive', 'passive@jinear.test', FALSE, FALSE, 'EN', 'UTC', 'jpa-auth-passive-account', TIMESTAMP '2026-01-05 10:00:00');

INSERT INTO account_role (account_role_id, account_id, role, idate) VALUES (9200, 'jpa-auth-account-old', 'USER', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO account_role (account_role_id, account_id, role, idate) VALUES (9201, 'jpa-auth-account-old', 'ADMIN', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO account_role (account_role_id, account_id, role, passive_id, idate) VALUES (9202, 'jpa-auth-account-new', 'ADMIN', 'jpa-auth-passive-role', TIMESTAMP '2026-01-03 10:00:00');
INSERT INTO account_role (account_role_id, account_id, role, idate) VALUES (9203, 'jpa-auth-account-passive', 'ADMIN', TIMESTAMP '2026-01-05 10:00:00');
INSERT INTO account_role (account_role_id, account_id, role, idate) VALUES (9204, 'jpa-auth-account-middle', 'ADMIN', TIMESTAMP '2026-01-02 10:00:00');

INSERT INTO account_password (account_password_id, account_id, auto_generated, password, idate) VALUES ('jpa-auth-password-old', 'jpa-auth-account-old', FALSE, 'jpa-hash-old', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO account_password (account_password_id, account_id, auto_generated, password, passive_id, idate) VALUES ('jpa-auth-password-new', 'jpa-auth-account-new', TRUE, 'jpa-hash-new', 'jpa-auth-passive-password', TIMESTAMP '2026-01-03 10:00:00');

INSERT INTO account_communication_permission (account_communication_permission_id, account_id, email, push_notification, idate) VALUES ('jpa-auth-permission-old', 'jpa-auth-account-old', TRUE, FALSE, TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO account_communication_permission (account_communication_permission_id, account_id, email, push_notification, passive_id, idate) VALUES ('jpa-auth-permission-new', 'jpa-auth-account-new', TRUE, TRUE, 'jpa-auth-passive-permission', TIMESTAMP '2026-01-03 10:00:00');

INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('jpa-auth-username-old', 'jpa-auth-account-old', 'ACCOUNT', 'jpa-old', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO username (username_id, related_object_id, related_object_type, username, passive_id, idate) VALUES ('jpa-auth-username-new', 'jpa-auth-account-new', 'ACCOUNT', 'jpa-new', 'jpa-auth-passive-username', TIMESTAMP '2026-01-03 10:00:00');
