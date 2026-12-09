SET REFERENTIAL_INTEGRITY FALSE;

INSERT INTO workspace_member (workspace_member_id, workspace_id, account_id, role, idate) VALUES ('jpa-wm-owner', 'jpa-wm-workspace-1', 'jpa-wm-account-owner', 'OWNER', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO workspace_member (workspace_member_id, workspace_id, account_id, role, passive_id, idate) VALUES ('jpa-wm-admin-removed', 'jpa-wm-workspace-1', 'jpa-wm-account-removed', 'ADMIN', 'jpa-passive', TIMESTAMP '2026-01-01 10:30:00');
INSERT INTO workspace_member (workspace_member_id, workspace_id, account_id, role, idate) VALUES ('jpa-wm-admin-first', 'jpa-wm-workspace-1', 'jpa-wm-account-admin-first', 'ADMIN', TIMESTAMP '2026-01-01 11:00:00');
INSERT INTO workspace_member (workspace_member_id, workspace_id, account_id, role, idate) VALUES ('jpa-wm-admin-second', 'jpa-wm-workspace-1', 'jpa-wm-account-admin-second', 'ADMIN', TIMESTAMP '2026-01-01 12:00:00');
INSERT INTO workspace_member (workspace_member_id, workspace_id, account_id, role, idate) VALUES ('jpa-wm-member', 'jpa-wm-workspace-1', 'jpa-wm-account-member', 'MEMBER', TIMESTAMP '2026-01-01 13:00:00');
INSERT INTO workspace_member (workspace_member_id, workspace_id, account_id, role, idate) VALUES ('jpa-wm-member-other-workspace', 'jpa-wm-workspace-2', 'jpa-wm-account-member', 'GUEST', TIMESTAMP '2026-01-01 14:00:00');
