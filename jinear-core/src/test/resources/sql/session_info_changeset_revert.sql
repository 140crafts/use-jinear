DELETE FROM oauth_connection WHERE oauth_connection_id IN ('jpa-connection-active', 'jpa-connection-revoked');
DELETE FROM session_info WHERE session_info_id IN ('jpa-session-browser', 'jpa-session-connection', 'jpa-session-revoked');
