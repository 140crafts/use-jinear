SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM calendar_share_key WHERE calendar_share_key_id LIKE 'jpa-cal-%';
DELETE FROM calendar_member WHERE calendar_member_id LIKE 'jpa-cal-%';
DELETE FROM calendar WHERE calendar_id LIKE 'jpa-cal-%';
DELETE FROM account WHERE account_id LIKE 'jpa-cal-%';
DELETE FROM workspace WHERE workspace_id LIKE 'jpa-cal-%';
SET REFERENTIAL_INTEGRITY TRUE;
