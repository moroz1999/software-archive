-- E2E fixture comments (docs/domain/comments.md): on Elite a discussion of a member's comment, the moderator's reply
-- and the administrator's reply to that, and a fresh comment of the member, still theirs to change; one comment on a
-- person and one on a group. Ids are 00000000-0000-0000-00c1-{n}. A reply comes after the comment it answers.

INSERT INTO comment (id, software_id, person_id, group_id, parent_id, author_id, text, posted_at)
VALUES ('00000000-0000-0000-00c1-000000000001', '00000000-0000-0000-0001-000000000001', NULL, NULL, NULL,
        '00000000-0000-0000-0009-000000000003', 'Played it for weeks in 1990. See https://example.org/elite/ for maps.',
        '2026-11-20T10:00:00Z'),
       ('00000000-0000-0000-00c1-000000000004', '00000000-0000-0000-0001-000000000001', NULL, NULL, NULL,
        '00000000-0000-0000-0009-000000000003', 'The docking computer is hidden in the second menu.', now()),
       ('00000000-0000-0000-00c1-000000000005', NULL, '00000000-0000-0000-0003-000000000001', NULL, NULL,
        '00000000-0000-0000-0009-000000000003', 'One of the best coders of the scene.', '2026-11-22T10:00:00Z'),
       ('00000000-0000-0000-00c1-000000000006', NULL, NULL, '00000000-0000-0000-0005-000000000001', NULL,
        '00000000-0000-0000-0009-000000000002', 'Their cracks still load on a real machine.', '2026-11-23T10:00:00Z')
ON CONFLICT (id) DO UPDATE SET text = EXCLUDED.text, posted_at = EXCLUDED.posted_at;

INSERT INTO comment (id, software_id, parent_id, author_id, text, posted_at)
VALUES ('00000000-0000-0000-00c1-000000000002', '00000000-0000-0000-0001-000000000001',
        '00000000-0000-0000-00c1-000000000001', '00000000-0000-0000-0009-000000000002', 'Same here, on a Vector-06C.',
        '2026-11-21T10:00:00Z')
ON CONFLICT (id) DO UPDATE SET text = EXCLUDED.text, posted_at = EXCLUDED.posted_at;

INSERT INTO comment (id, software_id, parent_id, author_id, text, posted_at)
VALUES ('00000000-0000-0000-00c1-000000000003', '00000000-0000-0000-0001-000000000001',
        '00000000-0000-0000-00c1-000000000002', '00000000-0000-0000-0009-000000000001', 'Mine had the tape version.',
        '2026-11-21T12:00:00Z')
ON CONFLICT (id) DO UPDATE SET text = EXCLUDED.text, posted_at = EXCLUDED.posted_at;
