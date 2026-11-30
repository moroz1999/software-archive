-- Events keep the dates as precisely as their sources give them, and the results of their compos protect the works,
-- compos and events they name (docs/domain/events.md). The tables have had no writer before, so no row is reinterpreted.

-- A format is physical or online, or not known: an import cannot tell. A separate year is kept only while the start
-- date is unknown; the catalog year is the start year, else that year, else the end year.
ALTER TABLE event
    ALTER COLUMN type SET NOT NULL,
    ADD COLUMN format TEXT CONSTRAINT event_format_known CHECK (format IN ('physical', 'online')),
    ADD COLUMN year INTEGER,
    ADD COLUMN catalog_year INTEGER GENERATED ALWAYS AS (
        COALESCE(EXTRACT(YEAR FROM date_start)::INTEGER, year, EXTRACT(YEAR FROM date_end)::INTEGER)) STORED,
    ADD CONSTRAINT event_dates_in_order CHECK (date_start IS NULL OR date_end IS NULL OR date_end >= date_start),
    ADD CONSTRAINT event_year_without_start CHECK (year IS NULL OR date_start IS NULL),
    ADD CONSTRAINT event_end_not_before_year CHECK (
        year IS NULL OR date_end IS NULL OR EXTRACT(YEAR FROM date_end) >= year);

CREATE INDEX event_catalog_year_idx ON event (catalog_year);

ALTER TABLE compo
    ADD COLUMN results_url TEXT,
    ALTER COLUMN event_id SET NOT NULL,
    DROP CONSTRAINT compo_event_id_fkey,
    ADD CONSTRAINT compo_event_id_fkey FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE RESTRICT;

CREATE INDEX compo_event_idx ON compo (event_id);

-- An entry is a work in a compo once, with a place of 1 or more if one is recorded.
ALTER TABLE compo_entry
    ALTER COLUMN compo_id SET NOT NULL,
    ALTER COLUMN software_id SET NOT NULL,
    DROP CONSTRAINT compo_entry_compo_id_fkey,
    ADD CONSTRAINT compo_entry_compo_id_fkey FOREIGN KEY (compo_id) REFERENCES compo (id) ON DELETE RESTRICT,
    DROP CONSTRAINT compo_entry_software_id_fkey,
    ADD CONSTRAINT compo_entry_software_id_fkey FOREIGN KEY (software_id) REFERENCES software (id) ON DELETE RESTRICT,
    ADD CONSTRAINT compo_entry_placement_positive CHECK (placement IS NULL OR placement > 0),
    ADD CONSTRAINT compo_entry_compo_software_uq UNIQUE (compo_id, software_id);

CREATE INDEX compo_entry_software_idx ON compo_entry (software_id);

-- The types of compo of works, as ZXArt has them; the labels are translated by the interface.
INSERT INTO compo_category (code, label)
VALUES ('2d_demo', '2D demo'),
       ('basic', 'BASIC'),
       ('demo', 'Demo'),
       ('enhanced', 'Enhanced'),
       ('intro', 'Intro'),
       ('intro8', '8-byte intro'),
       ('intro16', '16-byte intro'),
       ('intro32', '32-byte intro'),
       ('intro64', '64-byte intro'),
       ('intro128', '128-byte intro'),
       ('intro256', '256-byte intro'),
       ('intro512', '512-byte intro'),
       ('intro1k', '1K intro'),
       ('intro4k', '4K intro'),
       ('invitation', 'Invitation'),
       ('procedural256', '256-byte procedural graphics'),
       ('procedural512', '512-byte procedural graphics'),
       ('procedural1k', '1K procedural graphics'),
       ('procedural4k', '4K procedural graphics'),
       ('realtime_coding', 'Realtime coding'),
       ('game', 'Game'),
       ('basic_game', 'BASIC game'),
       ('wild', 'Wild'),
       ('related', 'Related'),
       ('graphics', 'Graphics'),
       ('out', 'Out of competition'),
       ('gravedigger', 'Gravedigger'),
       ('musicdisk', 'Music disk'),
       ('utility', 'Utility'),
       ('onescene', 'One scene'),
       ('amigademo', 'Amiga demo');
