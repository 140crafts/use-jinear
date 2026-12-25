DELETE FROM workspace_activity WHERE workspace_activity_id IN ('jpa-waf-known', 'jpa-waf-not-shown', 'jpa-waf-from-later-release', 'jpa-waf-rolled-back', 'jpa-waf-other-workspace', 'jpa-waf-project-2', 'jpa-waf-project-2-task');
DELETE FROM task WHERE task_id = 'jpa-waf-task';
