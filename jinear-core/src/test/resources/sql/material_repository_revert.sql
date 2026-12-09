SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM material_access WHERE material_access_id LIKE 'jpa-mt-%';
DELETE FROM material WHERE material_id LIKE 'jpa-mt-%';
DELETE FROM media WHERE media_id LIKE 'jpa-mt-%';
SET REFERENTIAL_INTEGRITY TRUE;
