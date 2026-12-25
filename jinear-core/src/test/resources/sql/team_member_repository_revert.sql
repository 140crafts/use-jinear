DELETE FROM project_member WHERE project_member_id IN ('jpa-tm-membership-1', 'jpa-tm-membership-2', 'jpa-tm-membership-3', 'jpa-tm-membership-4', 'jpa-tm-membership-removed', 'jpa-tm-membership-6', 'jpa-tm-membership-other-workspace', 'jpa-tm-membership-in-removed-team', 'jpa-tm-membership-in-archived-team');
DELETE FROM project WHERE project_id IN ('jpa-tm-team-a', 'jpa-tm-team-b', 'jpa-tm-team-c', 'jpa-tm-team-removed', 'jpa-tm-team-other-workspace', 'jpa-tm-team-archived');
DELETE FROM username WHERE username_id IN ('jpa-tm-username-zeynep', 'jpa-tm-username-ali', 'jpa-tm-username-mert', 'jpa-tm-username-aaron');
DELETE FROM account WHERE account_id IN ('jpa-tm-account-zeynep', 'jpa-tm-account-ali', 'jpa-tm-account-mert', 'jpa-tm-account-aaron');
