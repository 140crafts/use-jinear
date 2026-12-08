DELETE FROM rich_text_version WHERE rich_text_version_id IN ('jpa-rich-text-version-1', 'jpa-rich-text-version-2', 'jpa-rich-text-version-3', 'jpa-rich-text-version-deleted', 'jpa-rich-text-version-other');
DELETE FROM rich_text_update WHERE rich_text_update_id IN ('jpa-rich-text-update-1', 'jpa-rich-text-update-2', 'jpa-rich-text-update-3', 'jpa-rich-text-update-other');
DELETE FROM rich_text WHERE rich_text_id IN ('jpa-rich-text', 'jpa-rich-text-task', 'jpa-rich-text-deleted');
