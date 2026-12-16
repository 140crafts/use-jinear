SET REFERENTIAL_INTEGRITY FALSE;
DELETE FROM material_access WHERE material_access_id IN ('it-material-access-shared-owner', 'it-material-access-shared-member', 'it-material-access-restricted-owner');
DELETE FROM material WHERE material_id IN ('it-material-projects', 'it-material-designs', 'it-material-report', 'it-material-private-notes', 'it-material-shared', 'it-material-restricted', 'it-material-member-folder', 'it-material-draft', 'it-material-outsider');
DELETE FROM media WHERE media_id IN ('it-media-report', 'it-media-draft');
SET REFERENTIAL_INTEGRITY TRUE;
