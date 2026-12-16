SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM material_access WHERE material_access_id LIKE 'jpa-ms-%';
DELETE FROM material WHERE material_id LIKE 'jpa-ms-%';
DELETE FROM media WHERE media_id LIKE 'jpa-ms-%';
DELETE FROM workspace_member WHERE workspace_member_id LIKE 'jpa-ms-%';
DELETE FROM workspace WHERE workspace_id LIKE 'jpa-ms-%';
SET REFERENTIAL_INTEGRITY TRUE;
