INSERT INTO session_info (session_info_id, account_id, provider, idate, last_active_at, expires_at, remote_addr, user_agent) VALUES ('it-session-member-phone', 'it-account-member', 'OTP_MAIL', TIMESTAMP '2026-01-03 10:00:00', DATEADD('HOUR', -2, CURRENT_TIMESTAMP), DATEADD('DAY', 30, CURRENT_TIMESTAMP), '203.0.113.7', 'Mozilla/5.0 (iPhone)');
INSERT INTO session_info (session_info_id, account_id, provider, idate, expires_at) VALUES ('it-session-member-expired', 'it-account-member', 'OTP_MAIL', TIMESTAMP '2026-01-01 10:00:00', DATEADD('DAY', -1, CURRENT_TIMESTAMP));
INSERT INTO session_info (session_info_id, account_id, provider, idate, expires_at, ended_at, end_reason) VALUES ('it-session-member-ended', 'it-account-member', 'OTP_MAIL', TIMESTAMP '2026-01-01 10:00:00', DATEADD('DAY', 30, CURRENT_TIMESTAMP), CURRENT_TIMESTAMP, 'LOGOUT');
INSERT INTO session_info (session_info_id, account_id, provider, idate, oauth_connection_id, client_name) VALUES ('it-session-member-connection', 'it-account-member', 'OAUTH_CONNECTION', TIMESTAMP '2026-01-03 10:00:00', 'it-oauth-connection-member', 'IT Assistant');
INSERT INTO session_info (session_info_id, account_id, provider, idate, expires_at) VALUES ('it-session-outsider-phone', 'it-account-outsider', 'OTP_MAIL', TIMESTAMP '2026-01-03 10:00:00', DATEADD('DAY', 30, CURRENT_TIMESTAMP));

UPDATE oauth_connection SET session_info_id = 'it-session-member-connection' WHERE oauth_connection_id = 'it-oauth-connection-member';

INSERT INTO notification_target (notification_target_id, external_target_id, account_id, session_info_id, target_type, provider, idate) VALUES ('it-target-member-phone', 'it-token-phone', 'it-account-member', 'it-session-member-phone', 0, 0, CURRENT_TIMESTAMP);
