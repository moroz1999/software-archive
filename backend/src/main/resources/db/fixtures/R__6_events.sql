-- E2E fixture events (docs/domain/events.md): a party in Saint Petersburg with a tie for the first place, a party
-- spanning two years in Helsinki, an online competition of one day, a party known only by its year, a future party
-- without compos yet. Elite has results in two compos of one party and in a compo of another, once with no place.
-- Ids: events 00000000-0000-0000-00e0-{n}, compos ...00e1-{n}, entries ...00e2-{n}, locations ...00e3-{n}.

INSERT INTO event (id, name, type, format, date_start, date_end, year, description, website)
VALUES ('00000000-0000-0000-00e0-000000000001', 'Chaos Constructions 2023', 'demoparty', 'physical',
        '2023-08-26', '2023-08-27', NULL, 'The oldest demoparty of Russia.', 'https://chaosconstructions.ru'),
       ('00000000-0000-0000-00e0-000000000002', 'DiHalt 2024 Winter', 'demoparty', 'physical',
        '2023-12-30', '2024-01-02', NULL, NULL, NULL),
       ('00000000-0000-0000-00e0-000000000003', 'Online Byte Battle 2024', 'competition', 'online',
        '2024-05-01', '2024-05-01', NULL, 'Held on a stream.', NULL),
       ('00000000-0000-0000-00e0-000000000004', 'Forgotten Party', 'demoparty', NULL, NULL, NULL, 1995, NULL, NULL),
       ('00000000-0000-0000-00e0-000000000005', 'Future Party 2027', 'demoparty', 'physical',
        '2027-08-01', NULL, NULL, NULL, NULL)
ON CONFLICT (id) DO UPDATE SET name = EXCLUDED.name, type = EXCLUDED.type, format = EXCLUDED.format,
                               date_start = EXCLUDED.date_start, date_end = EXCLUDED.date_end, year = EXCLUDED.year,
                               description = EXCLUDED.description, website = EXCLUDED.website;

-- Saint Petersburg, Russia; Helsinki, Finland.
INSERT INTO entity_location (id, entity_type, entity_id, country_id, city_id, is_primary)
VALUES ('00000000-0000-0000-00e3-000000000001', 'EVENT', '00000000-0000-0000-00e0-000000000001',
        '00000000-0000-0000-0002-000000000002', '00000000-0000-0000-0002-000000000202', TRUE),
       ('00000000-0000-0000-00e3-000000000002', 'EVENT', '00000000-0000-0000-00e0-000000000002',
        '00000000-0000-0000-0002-000000000006', '00000000-0000-0000-0002-000000000601', TRUE)
ON CONFLICT (id) DO UPDATE SET entity_id = EXCLUDED.entity_id, country_id = EXCLUDED.country_id,
                               city_id = EXCLUDED.city_id, is_primary = EXCLUDED.is_primary;

INSERT INTO compo (id, event_id, name, category, results_url)
VALUES ('00000000-0000-0000-00e1-000000000001', '00000000-0000-0000-00e0-000000000001', 'ZX Tiny Intro', 'intro256',
        'https://chaosconstructions.ru/results/2023.txt'),
       ('00000000-0000-0000-00e1-000000000002', '00000000-0000-0000-00e0-000000000001', 'Wild', 'wild', NULL),
       ('00000000-0000-0000-00e1-000000000003', '00000000-0000-0000-00e0-000000000001', 'Fast Music', NULL, NULL),
       ('00000000-0000-0000-00e1-000000000004', '00000000-0000-0000-00e0-000000000002', 'Demo', 'demo', NULL),
       ('00000000-0000-0000-00e1-000000000005', '00000000-0000-0000-00e0-000000000003', 'Byte Battle', 'intro256',
        NULL)
ON CONFLICT (id) DO UPDATE SET name = EXCLUDED.name, category = EXCLUDED.category,
                               results_url = EXCLUDED.results_url;

-- Elite and Tetris share the first place of ZX Tiny Intro; Elite is in Demo of DiHalt without a recorded place.
INSERT INTO compo_entry (id, compo_id, software_id, placement, notes)
VALUES ('00000000-0000-0000-00e2-000000000001', '00000000-0000-0000-00e1-000000000001',
        '00000000-0000-0000-0001-000000000001', 1, NULL),
       ('00000000-0000-0000-00e2-000000000002', '00000000-0000-0000-00e1-000000000001',
        '00000000-0000-0000-0001-000000000004', 1, 'Shared first place'),
       ('00000000-0000-0000-00e2-000000000003', '00000000-0000-0000-00e1-000000000001',
        '00000000-0000-0000-0001-000000000003', 3, NULL),
       ('00000000-0000-0000-00e2-000000000004', '00000000-0000-0000-00e1-000000000002',
        '00000000-0000-0000-0001-000000000001', 2, 'Party version'),
       ('00000000-0000-0000-00e2-000000000005', '00000000-0000-0000-00e1-000000000004',
        '00000000-0000-0000-0001-000000000001', NULL, 'Shown out of competition'),
       ('00000000-0000-0000-00e2-000000000006', '00000000-0000-0000-00e1-000000000004',
        '00000000-0000-0000-0001-000000000002', 1, NULL),
       ('00000000-0000-0000-00e2-000000000007', '00000000-0000-0000-00e1-000000000005',
        '00000000-0000-0000-0001-000000000003', 1, NULL)
ON CONFLICT (id) DO UPDATE SET placement = EXCLUDED.placement, notes = EXCLUDED.notes;
