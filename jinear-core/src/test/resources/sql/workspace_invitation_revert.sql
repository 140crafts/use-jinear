DELETE FROM token WHERE token_id = 'it-token-invitation-guest';

DELETE FROM workspace_invitation WHERE workspace_invitation_id = 'it-invitation-outsider-workspace';
DELETE FROM workspace_invitation WHERE workspace_invitation_id = 'it-invitation-guest';

UPDATE workspace SET tier = 0 WHERE workspace_id = 'it-workspace';
