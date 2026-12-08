DELETE FROM note_tag_assignment WHERE note_tag_assignment_id = 'it-note-tag-assignment-root-urgent';

DELETE FROM note_tag WHERE note_tag_id IN ('it-note-tag-urgent', 'it-note-tag-later', 'it-note-tag-private');

DELETE FROM note WHERE note_id IN ('it-note-root', 'it-note-child', 'it-note-grandchild', 'it-note-second-root', 'it-note-private', 'it-note-shared', 'it-note-draft-owner', 'it-note-draft-member', 'it-note-outsider');

DELETE FROM rich_text WHERE rich_text_id IN ('it-rich-text-root', 'it-rich-text-child', 'it-rich-text-grandchild', 'it-rich-text-second-root', 'it-rich-text-private', 'it-rich-text-shared', 'it-rich-text-draft-owner', 'it-rich-text-draft-member', 'it-rich-text-outsider');
