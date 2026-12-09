SET REFERENTIAL_INTEGRITY FALSE;
INSERT INTO workspace (workspace_id, title, tier, idate) VALUES ('jpa-cal-workspace', 'Calendar workspace', 0, TIMESTAMP '2026-01-01 08:00:00');
INSERT INTO workspace (workspace_id, title, tier, idate) VALUES ('jpa-cal-workspace-two', 'Other calendar workspace', 0, TIMESTAMP '2026-01-01 08:01:00');
INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, time_zone, idate) VALUES ('jpa-cal-account-one', 'cal-one@jinear.test', TRUE, FALSE, 'EN', 'UTC', TIMESTAMP '2026-01-01 08:00:00');
INSERT INTO account (account_id, email, email_confirmed, ghost, locale_type, time_zone, idate) VALUES ('jpa-cal-account-two', 'cal-two@jinear.test', TRUE, FALSE, 'EN', 'UTC', TIMESTAMP '2026-01-01 08:01:00');

INSERT INTO calendar (calendar_id, workspace_id, initialized_by, integration_info_id, name, idate) VALUES ('jpa-cal-first', 'jpa-cal-workspace', 'jpa-cal-account-one', 'jpa-cal-integration', 'First', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO calendar (calendar_id, workspace_id, initialized_by, integration_info_id, name, idate) VALUES ('jpa-cal-second', 'jpa-cal-workspace', 'jpa-cal-account-one', 'jpa-cal-integration', 'Second', TIMESTAMP '2026-01-01 09:01:00');
INSERT INTO calendar (calendar_id, workspace_id, initialized_by, integration_info_id, name, idate) VALUES ('jpa-cal-other-integration', 'jpa-cal-workspace', 'jpa-cal-account-one', 'jpa-cal-integration-two', 'Other integration', TIMESTAMP '2026-01-01 09:02:00');
INSERT INTO calendar (calendar_id, workspace_id, initialized_by, integration_info_id, name, idate) VALUES ('jpa-cal-other-initializer', 'jpa-cal-workspace', 'jpa-cal-account-two', 'jpa-cal-integration', 'Other initializer', TIMESTAMP '2026-01-01 09:03:00');
INSERT INTO calendar (calendar_id, workspace_id, initialized_by, integration_info_id, name, idate) VALUES ('jpa-cal-other-workspace', 'jpa-cal-workspace-two', 'jpa-cal-account-one', 'jpa-cal-integration', 'Other workspace', TIMESTAMP '2026-01-01 09:04:00');
INSERT INTO calendar (calendar_id, workspace_id, initialized_by, integration_info_id, name, idate, passive_id) VALUES ('jpa-cal-deleted', 'jpa-cal-workspace', 'jpa-cal-account-one', 'jpa-cal-integration', 'Deleted', TIMESTAMP '2026-01-01 09:05:00', 'jpa-passive');

INSERT INTO calendar_member (calendar_member_id, account_id, workspace_id, calendar_id, idate) VALUES ('jpa-cal-member-one-first', 'jpa-cal-account-one', 'jpa-cal-workspace', 'jpa-cal-first', TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO calendar_member (calendar_member_id, account_id, workspace_id, calendar_id, idate) VALUES ('jpa-cal-member-one-second', 'jpa-cal-account-one', 'jpa-cal-workspace', 'jpa-cal-second', TIMESTAMP '2026-01-02 10:01:00');
INSERT INTO calendar_member (calendar_member_id, account_id, workspace_id, calendar_id, idate) VALUES ('jpa-cal-member-two-first', 'jpa-cal-account-two', 'jpa-cal-workspace', 'jpa-cal-first', TIMESTAMP '2026-01-02 10:02:00');
INSERT INTO calendar_member (calendar_member_id, account_id, workspace_id, calendar_id, idate, passive_id) VALUES ('jpa-cal-member-one-removed', 'jpa-cal-account-one', 'jpa-cal-workspace', 'jpa-cal-other-integration', TIMESTAMP '2026-01-02 10:03:00', 'jpa-cal-old-passive');
INSERT INTO calendar_member (calendar_member_id, account_id, workspace_id, calendar_id, idate) VALUES ('jpa-cal-member-one-other-workspace', 'jpa-cal-account-one', 'jpa-cal-workspace-two', 'jpa-cal-other-workspace', TIMESTAMP '2026-01-02 10:04:00');
INSERT INTO calendar_member (calendar_member_id, account_id, workspace_id, calendar_id, idate, passive_id) VALUES ('jpa-cal-member-two-first-removed', 'jpa-cal-account-two', 'jpa-cal-workspace', 'jpa-cal-first', TIMESTAMP '2026-01-02 09:00:00', 'jpa-cal-old-passive');

INSERT INTO calendar_share_key (calendar_share_key_id, account_id, workspace_id, shareable_key, idate) VALUES ('jpa-cal-share-key-one', 'jpa-cal-account-one', 'jpa-cal-workspace', 'jpa-cal-key-one', TIMESTAMP '2026-01-03 10:00:00');
INSERT INTO calendar_share_key (calendar_share_key_id, account_id, workspace_id, shareable_key, idate) VALUES ('jpa-cal-share-key-two', 'jpa-cal-account-two', 'jpa-cal-workspace', 'jpa-cal-key-two', TIMESTAMP '2026-01-03 10:01:00');
INSERT INTO calendar_share_key (calendar_share_key_id, account_id, workspace_id, shareable_key, idate, passive_id) VALUES ('jpa-cal-share-key-revoked', 'jpa-cal-account-one', 'jpa-cal-workspace-two', 'jpa-cal-key-revoked', TIMESTAMP '2026-01-03 10:02:00', 'jpa-passive');
SET REFERENTIAL_INTEGRITY TRUE;
