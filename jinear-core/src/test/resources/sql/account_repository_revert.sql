DELETE FROM username WHERE username_id IN ('jpa-auth-username-old', 'jpa-auth-username-new');
DELETE FROM account_communication_permission WHERE account_communication_permission_id IN ('jpa-auth-permission-old', 'jpa-auth-permission-new');
DELETE FROM account_password WHERE account_password_id IN ('jpa-auth-password-old', 'jpa-auth-password-new');
DELETE FROM account_role WHERE account_role_id IN (9200, 9201, 9202, 9203, 9204);
DELETE FROM account WHERE account_id IN ('jpa-auth-account-old', 'jpa-auth-account-middle', 'jpa-auth-account-new', 'jpa-auth-account-ghost', 'jpa-auth-account-passive');
