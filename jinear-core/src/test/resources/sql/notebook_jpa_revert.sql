DELETE FROM notebook_member WHERE notebook_member_id IN ('jpa-notebook-member-shared', 'jpa-notebook-member-shared-other', 'jpa-notebook-member-left');
DELETE FROM notebook WHERE notebook_id IN ('jpa-notebook-public', 'jpa-notebook-private', 'jpa-notebook-shared', 'jpa-notebook-shared-left', 'jpa-notebook-member-own', 'jpa-notebook-deleted', 'jpa-notebook-other-workspace');
