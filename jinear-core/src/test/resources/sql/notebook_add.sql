INSERT INTO notebook (notebook_id, workspace_id, owner_id, title, description, visibility, idate) VALUES ('it-notebook-private', 'it-workspace', 'it-account-owner', 'Owner private', 'Only the owner reads it', 0, TIMESTAMP '2026-01-01 10:00:00');
INSERT INTO notebook (notebook_id, workspace_id, owner_id, title, description, visibility, idate) VALUES ('it-notebook-shared', 'it-workspace', 'it-account-owner', 'Owner shared', 'Shared with the member', 1, TIMESTAMP '2026-01-01 11:00:00');
INSERT INTO notebook (notebook_id, workspace_id, owner_id, title, description, visibility, idate) VALUES ('it-notebook-shared-empty', 'it-workspace', 'it-account-owner', 'Owner shared without members', NULL, 1, TIMESTAMP '2026-01-01 12:00:00');
INSERT INTO notebook (notebook_id, workspace_id, owner_id, title, description, visibility, idate) VALUES ('it-notebook-of-member', 'it-workspace', 'it-account-member', 'Member private', NULL, 0, TIMESTAMP '2026-01-01 13:00:00');

INSERT INTO notebook_member (notebook_member_id, notebook_id, account_id, workspace_id, idate) VALUES ('it-notebook-member-member', 'it-notebook-shared', 'it-account-member', 'it-workspace', TIMESTAMP '2026-01-01 11:30:00');
