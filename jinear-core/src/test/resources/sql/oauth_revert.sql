DELETE FROM oauth_authorization_code WHERE oauth_authorization_code_id IN ('it-oauth-code-expired');
DELETE FROM oauth_authorization_request WHERE oauth_authorization_request_id IN ('it-oauth-request-pending', 'it-oauth-request-without-offline-access', 'it-oauth-request-desktop', 'it-oauth-request-expired', 'it-oauth-request-answered');
DELETE FROM oauth_refresh_token WHERE oauth_refresh_token_id IN ('it-oauth-refresh-member', 'it-oauth-refresh-member-expired');
DELETE FROM oauth_connection WHERE oauth_connection_id IN ('it-oauth-connection-member', 'it-oauth-connection-owner', 'it-oauth-connection-member-revoked');
DELETE FROM oauth_client WHERE oauth_client_id IN ('it-oauth-client-row-assistant', 'it-oauth-client-row-desktop', 'it-oauth-client-row-revoked');
