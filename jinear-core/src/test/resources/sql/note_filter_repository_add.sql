SET REFERENTIAL_INTEGRITY FALSE;

INSERT INTO rich_text (rich_text_id, related_object_id, "value", "type", source_stack, "format", yjs_state, yjs_state_seq, update_seq, idate, udate) VALUES ('jpa-nf-rich-text-edited', 'jpa-nf-note-first', '<p>Body</p>', 'NOTE', 'TIPTAP', 0, NULL, 0, 1, TIMESTAMP '2026-01-01 09:00:00', TIMESTAMP '2026-02-01 09:00:00');
INSERT INTO rich_text (rich_text_id, related_object_id, "value", "type", source_stack, "format", yjs_state, yjs_state_seq, update_seq, idate) VALUES ('jpa-nf-rich-text-created', 'jpa-nf-note-second', '<p>Body</p>', 'NOTE', 'TIPTAP', 0, NULL, 0, 0, TIMESTAMP '2026-01-15 09:00:00');

INSERT INTO note (note_id, notebook_id, workspace_id, owner_id, parent_note_id, title, rich_text_id, idate) VALUES ('jpa-nf-note-first', 'jpa-nf-notebook-one', 'jpa-nf-workspace', 'jpa-nf-owner', NULL, 'First', 'jpa-nf-rich-text-edited', TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO note (note_id, notebook_id, workspace_id, owner_id, parent_note_id, title, rich_text_id, idate) VALUES ('jpa-nf-note-second', 'jpa-nf-notebook-one', 'jpa-nf-workspace', 'jpa-nf-owner', 'jpa-nf-note-first', 'Second', 'jpa-nf-rich-text-created', TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO note (note_id, notebook_id, workspace_id, owner_id, parent_note_id, title, rich_text_id, idate) VALUES ('jpa-nf-note-third', 'jpa-nf-notebook-two', 'jpa-nf-workspace', 'jpa-nf-other-owner', NULL, 'Third', NULL, TIMESTAMP '2026-01-03 10:00:00');
INSERT INTO note (note_id, notebook_id, workspace_id, owner_id, parent_note_id, title, rich_text_id, idate) VALUES ('jpa-nf-note-without-notebook', NULL, 'jpa-nf-workspace', 'jpa-nf-owner', NULL, 'Loose', NULL, TIMESTAMP '2026-01-04 10:00:00');
INSERT INTO note (note_id, notebook_id, workspace_id, owner_id, parent_note_id, title, rich_text_id, idate) VALUES ('jpa-nf-note-other-workspace', 'jpa-nf-notebook-one', 'jpa-nf-workspace-two', 'jpa-nf-owner', NULL, 'Elsewhere', NULL, TIMESTAMP '2026-01-05 10:00:00');
INSERT INTO note (note_id, notebook_id, workspace_id, owner_id, parent_note_id, title, rich_text_id, idate, passive_id) VALUES ('jpa-nf-note-deleted', 'jpa-nf-notebook-one', 'jpa-nf-workspace', 'jpa-nf-owner', NULL, 'Deleted', NULL, TIMESTAMP '2026-01-06 10:00:00', 'jpa-passive');

SET REFERENTIAL_INTEGRITY TRUE;
