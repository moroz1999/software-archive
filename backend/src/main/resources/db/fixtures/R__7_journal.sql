-- E2E fixture journal (docs/domain/journal.md): the administrator added Elite and later edited it. Ids are
-- -1000 and below, away from the rows the archive writes.

INSERT INTO journal_entry (id, at, user_id, action, subject_type, subject_id, parameters)
VALUES (-1001, '2026-03-04T10:00:00Z', '00000000-0000-0000-0009-000000000001', 'software.create', 'software',
        '00000000-0000-0000-0001-000000000001', '{"title": "Elite", "platform": "vector"}'),
       (-1002, '2026-12-03T10:00:00Z', '00000000-0000-0000-0009-000000000001', 'software.update', 'software',
        '00000000-0000-0000-0001-000000000001',
        '{"id": "00000000-0000-0000-0001-000000000001", "title": "Elite", "description": "Space trading and combat."}')
ON CONFLICT (id) DO UPDATE SET at = EXCLUDED.at, action = EXCLUDED.action, parameters = EXCLUDED.parameters;
