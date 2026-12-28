INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, idate) VALUES ('it-account-owner', 'owner@jinear.test', TRUE, FALSE, 'EN', CURRENT_TIMESTAMP);
INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, idate) VALUES ('it-account-member', 'member@jinear.test', TRUE, FALSE, 'EN', CURRENT_TIMESTAMP);
INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, idate) VALUES ('it-account-outsider', 'outsider@jinear.test', TRUE, FALSE, 'EN', CURRENT_TIMESTAMP);

INSERT INTO account_role (account_role_id, account_id, role, idate) VALUES (9001, 'it-account-owner', 'USER', CURRENT_TIMESTAMP);
INSERT INTO account_role (account_role_id, account_id, role, idate) VALUES (9002, 'it-account-member', 'USER', CURRENT_TIMESTAMP);
INSERT INTO account_role (account_role_id, account_id, role, idate) VALUES (9003, 'it-account-outsider', 'USER', CURRENT_TIMESTAMP);

INSERT INTO account_password (account_password_id, account_id, auto_generated, password, idate) VALUES ('it-password-owner', 'it-account-owner', FALSE, '$2a$10$snb0hZYbw7oBdlCkFx6DNe338jWtIxHVpOspFVTgJy5M6oEFkv9wK', CURRENT_TIMESTAMP);
INSERT INTO account_password (account_password_id, account_id, auto_generated, password, idate) VALUES ('it-password-member', 'it-account-member', FALSE, '$2a$10$JXZRcYQ8Nz9bricemHsf/uIujvNUOIndawTO2M.n7ucOedGS9KiIy', CURRENT_TIMESTAMP);
INSERT INTO account_password (account_password_id, account_id, auto_generated, password, idate) VALUES ('it-password-outsider', 'it-account-outsider', FALSE, '$2a$10$lTf1zj2rtq3wgBlsglAPtOlFBrdAJbQCQFdi9Im06HLV4ve9AtIlK', CURRENT_TIMESTAMP);

INSERT INTO account_communication_permission (account_communication_permission_id, account_id, email, push_notification, idate) VALUES ('it-permission-owner', 'it-account-owner', TRUE, FALSE, CURRENT_TIMESTAMP);
INSERT INTO account_communication_permission (account_communication_permission_id, account_id, email, push_notification, idate) VALUES ('it-permission-member', 'it-account-member', TRUE, FALSE, CURRENT_TIMESTAMP);
INSERT INTO account_communication_permission (account_communication_permission_id, account_id, email, push_notification, idate) VALUES ('it-permission-outsider', 'it-account-outsider', TRUE, FALSE, CURRENT_TIMESTAMP);

INSERT INTO workspace (workspace_id, title, tier, idate) VALUES ('it-workspace', 'Jinear IT', 0, CURRENT_TIMESTAMP);
INSERT INTO workspace (workspace_id, title, tier, idate) VALUES ('it-workspace-outsider', 'Outsider IT', 0, CURRENT_TIMESTAMP);

INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('it-username-owner', 'it-account-owner', 'ACCOUNT', 'owner', CURRENT_TIMESTAMP);
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('it-username-member', 'it-account-member', 'ACCOUNT', 'member', CURRENT_TIMESTAMP);
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('it-username-outsider', 'it-account-outsider', 'ACCOUNT', 'outsider', CURRENT_TIMESTAMP);
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('it-username-workspace', 'it-workspace', 'WORKSPACE', 'jinear-it', CURRENT_TIMESTAMP);
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('it-username-workspace-outsider', 'it-workspace-outsider', 'WORKSPACE', 'outsider-it', CURRENT_TIMESTAMP);

INSERT INTO workspace_setting (workspace_setting_id, workspace_id, join_type, visibility, idate) VALUES ('it-setting-workspace', 'it-workspace', 'NEVER', 'HIDDEN_LISTED', CURRENT_TIMESTAMP);
INSERT INTO workspace_setting (workspace_setting_id, workspace_id, join_type, visibility, idate) VALUES ('it-setting-workspace-outsider', 'it-workspace-outsider', 'NEVER', 'HIDDEN_LISTED', CURRENT_TIMESTAMP);

INSERT INTO workspace_member (workspace_member_id, account_id, workspace_id, role, idate) VALUES ('it-workspace-member-owner', 'it-account-owner', 'it-workspace', 'OWNER', CURRENT_TIMESTAMP);
INSERT INTO workspace_member (workspace_member_id, account_id, workspace_id, role, idate) VALUES ('it-workspace-member-member', 'it-account-member', 'it-workspace', 'MEMBER', CURRENT_TIMESTAMP);
INSERT INTO workspace_member (workspace_member_id, account_id, workspace_id, role, idate) VALUES ('it-workspace-member-outsider', 'it-account-outsider', 'it-workspace-outsider', 'OWNER', CURRENT_TIMESTAMP);

INSERT INTO project (project_id, workspace_id, name, tag, username, initialized_by, task_visibility, project_state, join_method, visibility, idate) VALUES ('it-project', 'it-workspace', 'Jinear IT', 'jit', 'jit', 'it-account-owner', 0, 0, 'SYNC_MEMBERS_WITH_WORKSPACE', 'VISIBLE', CURRENT_TIMESTAMP);
INSERT INTO project (project_id, workspace_id, name, tag, username, initialized_by, task_visibility, project_state, join_method, visibility, idate) VALUES ('it-project-outsider', 'it-workspace-outsider', 'Outsider IT', 'out', 'out', 'it-account-outsider', 0, 0, 'SYNC_MEMBERS_WITH_WORKSPACE', 'VISIBLE', CURRENT_TIMESTAMP);

INSERT INTO project_member (project_member_id, account_id, project_id, workspace_id, role, idate) VALUES ('it-project-member-owner', 'it-account-owner', 'it-project', 'it-workspace', 0, CURRENT_TIMESTAMP);
INSERT INTO project_member (project_member_id, account_id, project_id, workspace_id, role, idate) VALUES ('it-project-member-member', 'it-account-member', 'it-project', 'it-workspace', 1, CURRENT_TIMESTAMP);
INSERT INTO project_member (project_member_id, account_id, project_id, workspace_id, role, idate) VALUES ('it-project-member-outsider', 'it-account-outsider', 'it-project-outsider', 'it-workspace-outsider', 0, CURRENT_TIMESTAMP);

INSERT INTO project_workflow_status (project_workflow_status_id, project_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('it-status-backlog', 'it-project', 'it-workspace', 'Backlog', 'BACKLOG', 0, CURRENT_TIMESTAMP);
INSERT INTO project_workflow_status (project_workflow_status_id, project_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('it-status-not-started', 'it-project', 'it-workspace', 'Not Started', 'NOT_STARTED', 0, CURRENT_TIMESTAMP);
INSERT INTO project_workflow_status (project_workflow_status_id, project_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('it-status-started', 'it-project', 'it-workspace', 'Started', 'STARTED', 0, CURRENT_TIMESTAMP);
INSERT INTO project_workflow_status (project_workflow_status_id, project_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('it-status-completed', 'it-project', 'it-workspace', 'Completed', 'COMPLETED', 0, CURRENT_TIMESTAMP);
INSERT INTO project_workflow_status (project_workflow_status_id, project_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('it-status-cancelled', 'it-project', 'it-workspace', 'Cancelled', 'CANCELLED', 0, CURRENT_TIMESTAMP);
INSERT INTO project_workflow_status (project_workflow_status_id, project_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('it-outsider-status-backlog', 'it-project-outsider', 'it-workspace-outsider', 'Backlog', 'BACKLOG', 0, CURRENT_TIMESTAMP);
INSERT INTO project_workflow_status (project_workflow_status_id, project_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('it-outsider-status-not-started', 'it-project-outsider', 'it-workspace-outsider', 'Not Started', 'NOT_STARTED', 0, CURRENT_TIMESTAMP);
INSERT INTO project_workflow_status (project_workflow_status_id, project_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('it-outsider-status-started', 'it-project-outsider', 'it-workspace-outsider', 'Started', 'STARTED', 0, CURRENT_TIMESTAMP);
INSERT INTO project_workflow_status (project_workflow_status_id, project_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('it-outsider-status-completed', 'it-project-outsider', 'it-workspace-outsider', 'Completed', 'COMPLETED', 0, CURRENT_TIMESTAMP);
INSERT INTO project_workflow_status (project_workflow_status_id, project_id, workspace_id, name, workflow_state_group, "order", idate) VALUES ('it-outsider-status-cancelled', 'it-project-outsider', 'it-workspace-outsider', 'Cancelled', 'CANCELLED', 0, CURRENT_TIMESTAMP);

INSERT INTO notebook (notebook_id, workspace_id, owner_id, title, visibility, idate) VALUES ('it-notebook', 'it-workspace', 'it-account-owner', 'jinear-it', 2, CURRENT_TIMESTAMP);
INSERT INTO notebook (notebook_id, workspace_id, owner_id, title, visibility, idate) VALUES ('it-notebook-outsider', 'it-workspace-outsider', 'it-account-outsider', 'outsider-it', 2, CURRENT_TIMESTAMP);

INSERT INTO workspace_display_preference (workspace_display_preference_id, account_id, preferred_workspace_id, preferred_project_id, idate) VALUES ('it-preference-owner', 'it-account-owner', 'it-workspace', 'it-project', CURRENT_TIMESTAMP);
INSERT INTO workspace_display_preference (workspace_display_preference_id, account_id, preferred_workspace_id, preferred_project_id, idate) VALUES ('it-preference-member', 'it-account-member', 'it-workspace', 'it-project', CURRENT_TIMESTAMP);
INSERT INTO workspace_display_preference (workspace_display_preference_id, account_id, preferred_workspace_id, preferred_project_id, idate) VALUES ('it-preference-outsider', 'it-account-outsider', 'it-workspace-outsider', 'it-project-outsider', CURRENT_TIMESTAMP);
