DELETE FROM note_tag_assignment WHERE note_tag_assignment_id IN ('jpa-assignment-a-urgent', 'jpa-assignment-a-later', 'jpa-assignment-b-urgent', 'jpa-assignment-c-private', 'jpa-assignment-a-old');
DELETE FROM note_tag WHERE note_tag_id IN ('jpa-note-tag-urgent', 'jpa-note-tag-later', 'jpa-note-tag-deleted', 'jpa-note-tag-private');
DELETE FROM note WHERE note_id IN ('jpa-note-a', 'jpa-note-b', 'jpa-note-c', 'jpa-note-deleted');
