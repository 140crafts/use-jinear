INSERT INTO task (task_id, workspace_id, project_id, owner_id, workflow_status_id, project_tag_no, title, idate) VALUES ('it-comment-task', 'it-workspace', 'it-project', 'it-account-owner', 'it-status-not-started', 1, 'Discuss launch', TIMESTAMP '2026-01-01 09:00:00');
INSERT INTO task (task_id, workspace_id, project_id, owner_id, workflow_status_id, project_tag_no, title, idate) VALUES ('it-comment-other-task', 'it-workspace', 'it-project', 'it-account-owner', 'it-status-not-started', 2, 'Discuss pricing', TIMESTAMP '2026-01-01 09:01:00');

INSERT INTO rich_text (rich_text_id, related_object_id, "value", "type", source_stack, format, yjs_state_seq, update_seq, idate) VALUES ('it-comment-rt-owner', 'it-comment-owner', '<p>Owner comment</p>', 'TASK_COMMENT', 'TIPTAP', 0, 0, 0, TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO rich_text (rich_text_id, related_object_id, "value", "type", source_stack, format, yjs_state_seq, update_seq, idate) VALUES ('it-comment-rt-member', 'it-comment-member', '<p>Member comment</p>', 'TASK_COMMENT', 'TIPTAP', 0, 0, 0, TIMESTAMP '2026-01-02 10:05:00');
INSERT INTO rich_text (rich_text_id, related_object_id, "value", "type", source_stack, format, yjs_state_seq, update_seq, idate) VALUES ('it-comment-rt-other', 'it-comment-other', '<p>Other task comment</p>', 'TASK_COMMENT', 'TIPTAP', 0, 0, 0, TIMESTAMP '2026-01-02 10:10:00');

INSERT INTO comment (comment_id, task_id, owner_id, rich_text_id, idate) VALUES ('it-comment-owner', 'it-comment-task', 'it-account-owner', 'it-comment-rt-owner', TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO comment (comment_id, task_id, owner_id, rich_text_id, idate) VALUES ('it-comment-member', 'it-comment-task', 'it-account-member', 'it-comment-rt-member', TIMESTAMP '2026-01-02 10:05:00');
INSERT INTO comment (comment_id, task_id, owner_id, rich_text_id, idate) VALUES ('it-comment-other', 'it-comment-other-task', 'it-account-owner', 'it-comment-rt-other', TIMESTAMP '2026-01-02 10:10:00');
