DELETE FROM project_member WHERE project_member_id IN ('jpa-tm-membership-1', 'jpa-tm-membership-2', 'jpa-tm-membership-3', 'jpa-tm-membership-4', 'jpa-tm-membership-removed', 'jpa-tm-membership-6', 'jpa-tm-membership-other-workspace', 'jpa-tm-membership-in-removed-project', 'jpa-tm-membership-in-archived-project');
DELETE FROM project WHERE project_id IN ('jpa-tm-project-a', 'jpa-tm-project-b', 'jpa-tm-project-c', 'jpa-tm-project-removed', 'jpa-tm-project-other-workspace', 'jpa-tm-project-archived');
DELETE FROM username WHERE username_id IN ('jpa-tm-username-zeynep', 'jpa-tm-username-ali', 'jpa-tm-username-mert', 'jpa-tm-username-aaron');
DELETE FROM account WHERE account_id IN ('jpa-tm-account-zeynep', 'jpa-tm-account-ali', 'jpa-tm-account-mert', 'jpa-tm-account-aaron');
