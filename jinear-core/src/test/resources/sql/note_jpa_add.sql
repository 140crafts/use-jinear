INSERT INTO note (note_id, notebook_id, workspace_id, owner_id, parent_note_id, title, rich_text_id, idate) VALUES ('jpa-note-a', 'jpa-notebook-public', 'jpa-workspace', 'jpa-account-owner', NULL, 'Roadmap', NULL, TIMESTAMP '2026-01-02 10:00:00');
INSERT INTO note (note_id, notebook_id, workspace_id, owner_id, parent_note_id, title, rich_text_id, idate) VALUES ('jpa-note-b', 'jpa-notebook-public', 'jpa-workspace', 'jpa-account-owner', 'jpa-note-a', 'Milestones', NULL, TIMESTAMP '2026-01-02 11:00:00');
INSERT INTO note (note_id, notebook_id, workspace_id, owner_id, parent_note_id, title, rich_text_id, idate) VALUES ('jpa-note-c', 'jpa-notebook-private', 'jpa-workspace', 'jpa-account-owner', NULL, 'Secret plan', NULL, TIMESTAMP '2026-01-02 12:00:00');
INSERT INTO note (note_id, notebook_id, workspace_id, owner_id, parent_note_id, title, rich_text_id, passive_id, idate) VALUES ('jpa-note-deleted', 'jpa-notebook-public', 'jpa-workspace', 'jpa-account-owner', 'jpa-note-a', 'Deleted', NULL, 'jpa-passive', TIMESTAMP '2026-01-02 13:00:00');

INSERT INTO note_tag (note_tag_id, notebook_id, workspace_id, name, color, idate) VALUES ('jpa-note-tag-urgent', 'jpa-notebook-public', 'jpa-workspace', 'urgent', 'F76707', TIMESTAMP '2026-01-03 10:00:00');
INSERT INTO note_tag (note_tag_id, notebook_id, workspace_id, name, color, idate) VALUES ('jpa-note-tag-later', 'jpa-notebook-public', 'jpa-workspace', 'later', '1C7ED6', TIMESTAMP '2026-01-03 11:00:00');
INSERT INTO note_tag (note_tag_id, notebook_id, workspace_id, name, color, passive_id, idate) VALUES ('jpa-note-tag-deleted', 'jpa-notebook-public', 'jpa-workspace', 'old', '37B24D', 'jpa-passive', TIMESTAMP '2026-01-03 12:00:00');
INSERT INTO note_tag (note_tag_id, notebook_id, workspace_id, name, color, idate) VALUES ('jpa-note-tag-private', 'jpa-notebook-private', 'jpa-workspace', 'confidential', 'C92A2A', TIMESTAMP '2026-01-03 13:00:00');

INSERT INTO note_tag_assignment (note_tag_assignment_id, note_id, note_tag_id, idate) VALUES ('jpa-assignment-a-urgent', 'jpa-note-a', 'jpa-note-tag-urgent', TIMESTAMP '2026-01-04 10:00:00');
INSERT INTO note_tag_assignment (note_tag_assignment_id, note_id, note_tag_id, idate) VALUES ('jpa-assignment-a-later', 'jpa-note-a', 'jpa-note-tag-later', TIMESTAMP '2026-01-04 11:00:00');
INSERT INTO note_tag_assignment (note_tag_assignment_id, note_id, note_tag_id, idate) VALUES ('jpa-assignment-b-urgent', 'jpa-note-b', 'jpa-note-tag-urgent', TIMESTAMP '2026-01-04 12:00:00');
INSERT INTO note_tag_assignment (note_tag_assignment_id, note_id, note_tag_id, idate) VALUES ('jpa-assignment-c-private', 'jpa-note-c', 'jpa-note-tag-private', TIMESTAMP '2026-01-04 13:00:00');
INSERT INTO note_tag_assignment (note_tag_assignment_id, note_id, note_tag_id, passive_id, idate) VALUES ('jpa-assignment-a-old', 'jpa-note-a', 'jpa-note-tag-urgent', 'jpa-passive-old', TIMESTAMP '2026-01-04 09:00:00');
