DELETE FROM rich_text_update WHERE rich_text_update_id IN ('it-rich-text-update-first', 'it-rich-text-update-second');

DELETE FROM note WHERE note_id IN ('it-note-legacy', 'it-note-synced');

DELETE FROM rich_text WHERE rich_text_id IN ('it-rich-text-legacy', 'it-rich-text-synced', 'it-rich-text-task-detail');
