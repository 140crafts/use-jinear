SET REFERENTIAL_INTEGRITY FALSE;

INSERT INTO workspace_display_preference (workspace_display_preference_id, account_id, preferred_workspace_id, preferred_project_id, idate) VALUES ('jpa-wdp-active', 'jpa-wdp-account-active', 'jpa-wdp-workspace', 'jpa-wdp-project', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO workspace_display_preference (workspace_display_preference_id, account_id, preferred_workspace_id, preferred_project_id, passive_id, idate) VALUES ('jpa-wdp-only-removed', 'jpa-wdp-account-removed', 'jpa-wdp-workspace', 'jpa-wdp-project', 'jpa-passive', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO workspace_display_preference (workspace_display_preference_id, account_id, preferred_workspace_id, preferred_project_id, passive_id, idate) VALUES ('jpa-wdp-old', 'jpa-wdp-account-changed', 'jpa-wdp-workspace-old', 'jpa-wdp-project-old', 'jpa-passive', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO workspace_display_preference (workspace_display_preference_id, account_id, preferred_workspace_id, preferred_project_id, idate) VALUES ('jpa-wdp-new', 'jpa-wdp-account-changed', 'jpa-wdp-workspace', 'jpa-wdp-project', TIMESTAMP '2026-01-02 10:00:00');
