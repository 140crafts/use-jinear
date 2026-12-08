INSERT INTO rich_text (rich_text_id, related_object_id, "value", "type", source_stack, "format", yjs_state, yjs_state_seq, update_seq, idate) VALUES ('it-rich-text-legacy', 'it-note-legacy', '<p>Legacy body</p>', 'NOTE', 'TIPTAP', 0, NULL, 0, 0, TIMESTAMP '2026-01-05 10:00:00');
INSERT INTO rich_text (rich_text_id, related_object_id, "value", "type", source_stack, "format", yjs_state, yjs_state_seq, update_seq, idate) VALUES ('it-rich-text-synced', 'it-note-synced', '<p>Synced body</p>', 'NOTE', 'TIPTAP', 1, X'0000', 0, 2, TIMESTAMP '2026-01-05 11:00:00');
INSERT INTO rich_text (rich_text_id, related_object_id, "value", "type", source_stack, "format", yjs_state, yjs_state_seq, update_seq, idate) VALUES ('it-rich-text-task-detail', 'it-task-unknown', '<p>Task body</p>', 'TASK_DETAIL', 'TIPTAP', 1, X'0000', 0, 0, TIMESTAMP '2026-01-05 12:00:00');

INSERT INTO note (note_id, notebook_id, workspace_id, owner_id, parent_note_id, title, rich_text_id, idate) VALUES ('it-note-legacy', 'it-notebook', 'it-workspace', 'it-account-owner', NULL, 'Legacy note', 'it-rich-text-legacy', TIMESTAMP '2026-01-05 10:00:00');
INSERT INTO note (note_id, notebook_id, workspace_id, owner_id, parent_note_id, title, rich_text_id, idate) VALUES ('it-note-synced', 'it-notebook', 'it-workspace', 'it-account-owner', NULL, 'Synced note', 'it-rich-text-synced', TIMESTAMP '2026-01-05 11:00:00');

INSERT INTO rich_text_update (rich_text_update_id, rich_text_id, seq, update_bytes, idate) VALUES ('it-rich-text-update-first', 'it-rich-text-synced', 1, X'0101', TIMESTAMP '2026-01-05 11:10:00');
INSERT INTO rich_text_update (rich_text_update_id, rich_text_id, seq, update_bytes, idate) VALUES ('it-rich-text-update-second', 'it-rich-text-synced', 2, X'0202', TIMESTAMP '2026-01-05 11:20:00');
