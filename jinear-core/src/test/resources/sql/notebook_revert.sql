DELETE FROM notebook_member WHERE notebook_member_id = 'it-notebook-member-member';

DELETE FROM notebook WHERE notebook_id IN ('it-notebook-private', 'it-notebook-shared', 'it-notebook-shared-empty', 'it-notebook-of-member');
