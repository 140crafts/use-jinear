DELETE FROM mcp_usage_daily WHERE mcp_usage_daily_id IN ('it-mcp-daily-workspace', 'it-mcp-daily-outsider');

DELETE FROM mcp_tool_call_log WHERE mcp_tool_call_log_id IN ('it-mcp-log-list-tasks', 'it-mcp-log-update-task', 'it-mcp-log-outsider');

DELETE FROM oauth_connection WHERE oauth_connection_id IN ('it-oauth-connection-owner', 'it-oauth-connection-outsider', 'it-oauth-connection-revoked');

DELETE FROM oauth_client WHERE oauth_client_id = 'it-oauth-client';

UPDATE instance_flag SET flag_value = 'false' WHERE instance_flag_id = '01m6qh2c7kwfnbz3adye8tpr5x';
