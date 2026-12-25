DELETE FROM token WHERE token_id IN ('it-token-admin-email-confirm', 'it-token-admin-email-reset');
DELETE FROM project_member WHERE account_id = 'it-account-admin';
DELETE FROM username WHERE username_id = 'it-username-admin';
DELETE FROM account_role WHERE account_role_id = 9300;
DELETE FROM account WHERE account_id = 'it-account-admin';
