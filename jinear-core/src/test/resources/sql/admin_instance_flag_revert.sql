UPDATE instance_flag SET flag_value = 'true' WHERE flag_type IN (0, 1, 4, 5);
UPDATE instance_flag SET flag_value = 'false' WHERE flag_type IN (2, 3, 6, 7);
