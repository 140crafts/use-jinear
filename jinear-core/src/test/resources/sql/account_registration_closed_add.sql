UPDATE instance_flag SET flag_value = 'false' WHERE flag_type = 0;
INSERT INTO token (token_id, related_object, token_type, unique_token, common_token, expires_at, idate) VALUES ('it-token-email-login-newcomer', 'newcomer@jinear.test', 'EMAIL_LOGIN', 'it-newcomer-email-login-csrf', '654321', 4102444800000, CURRENT_TIMESTAMP);
