INSERT INTO session_info (session_info_id, account_id, provider, idate) VALUES ('jpa-session-browser', 'jpa-account', 'OTP_MAIL', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO session_info (session_info_id, account_id, provider, idate) VALUES ('jpa-session-connection', 'jpa-account', 'OAUTH_CONNECTION', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO session_info (session_info_id, account_id, provider, idate) VALUES ('jpa-session-revoked', 'jpa-account', 'OAUTH_CONNECTION', TIMESTAMP '2026-01-01 10:00:00');

INSERT INTO oauth_connection (oauth_connection_id, account_id, client_id, client_name, session_info_id, idate) VALUES ('jpa-connection-active', 'jpa-account', 'jpa-client', 'Claude', 'jpa-session-connection', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO oauth_connection (oauth_connection_id, account_id, client_id, client_name, session_info_id, passive_id, idate) VALUES ('jpa-connection-revoked', 'jpa-account', 'jpa-client-old', 'ChatGPT', 'jpa-session-revoked', 'jpa-passive', TIMESTAMP '2026-01-01 10:00:00');
