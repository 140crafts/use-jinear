UPDATE workspace SET tier = 1 WHERE workspace_id = 'it-workspace';

INSERT INTO workspace_invitation (workspace_invitation_id, workspace_id, initial_project_id, invited_by, email, for_role, status, idate) VALUES ('it-invitation-guest', 'it-workspace', 'it-project', 'it-account-owner', 'guest@jinear.test', 2, 0, CURRENT_TIMESTAMP);
INSERT INTO workspace_invitation (workspace_invitation_id, workspace_id, initial_project_id, invited_by, email, for_role, status, idate) VALUES ('it-invitation-outsider-workspace', 'it-workspace-outsider', 'it-project-outsider', 'it-account-outsider', 'pending@jinear.test', 2, 0, CURRENT_TIMESTAMP);

INSERT INTO token (token_id, related_object, token_type, unique_token, common_token, expires_at, idate) VALUES ('it-token-invitation-guest', 'it-invitation-guest', 'WORKSPACE_INVITATION', 'it-unique-token-guest', 'itcommontokenguest', 4102444800000, CURRENT_TIMESTAMP);
