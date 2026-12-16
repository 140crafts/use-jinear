DELETE FROM username WHERE username_id IN ('it-username-unconfirmed', 'it-username-generated');
DELETE FROM account_password WHERE account_password_id IN ('it-password-unconfirmed', 'it-password-generated');
DELETE FROM account_role WHERE account_role_id IN (9100, 9101);
DELETE FROM account WHERE account_id IN ('it-account-unconfirmed', 'it-account-generated');
