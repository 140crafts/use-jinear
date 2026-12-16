SET REFERENTIAL_INTEGRITY FALSE;

INSERT INTO workspace (workspace_id, title, tier, idate) VALUES ('jpa-ws-one', 'One', 0, TIMESTAMP '2030-01-01 10:00:00');
INSERT INTO workspace (workspace_id, title, tier, idate) VALUES ('jpa-ws-two', 'Two', 1, TIMESTAMP '2030-01-01 11:00:00');
INSERT INTO workspace (workspace_id, title, tier, passive_id, idate) VALUES ('jpa-ws-deleted', 'Deleted', 0, 'jpa-passive', TIMESTAMP '2030-01-01 12:00:00');
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('jpa-ws-username-one', 'jpa-ws-one', 'WORKSPACE', 'jpa-ws-handle-one', TIMESTAMP '2030-01-01 10:00:00');
INSERT INTO username (username_id, related_object_id, related_object_type, username, passive_id, idate) VALUES ('jpa-ws-username-two-old', 'jpa-ws-two', 'WORKSPACE', 'jpa-ws-old-handle', 'jpa-passive', TIMESTAMP '2029-01-01 10:00:00');
INSERT INTO username (username_id, related_object_id, related_object_type, username, idate) VALUES ('jpa-ws-username-deleted', 'jpa-ws-deleted', 'WORKSPACE', 'jpa-ws-handle-deleted', TIMESTAMP '2030-01-01 12:00:00');
