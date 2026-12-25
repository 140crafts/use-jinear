DELETE FROM workspace_activity WHERE workspace_activity_id LIKE 'jpa-was-%';
DELETE FROM task WHERE task_id LIKE 'jpa-was-%';
DELETE FROM material_access WHERE material_access_id LIKE 'jpa-was-%';
DELETE FROM material WHERE material_id LIKE 'jpa-was-%';
DELETE FROM notebook_member WHERE notebook_member_id LIKE 'jpa-was-%';
DELETE FROM notebook WHERE notebook_id LIKE 'jpa-was-%';
