-- The journal of what users do to the entries of the archive, and the moment each entry was last changed
-- (docs/domain/journal.md).

-- Who did what to which entry, when, to which other entry if any, and with what: the command of the action as JSON.
-- An action outlives the account of whoever did it and the entries it names.
CREATE TABLE journal_entry (
    id           bigserial   PRIMARY KEY,
    at           timestamptz NOT NULL,
    user_id      uuid        REFERENCES app_user (id) ON DELETE SET NULL,
    action       text        NOT NULL,
    subject_type text        NOT NULL,
    subject_id   uuid        NOT NULL,
    target_type  text,
    target_id    uuid,
    parameters   jsonb       NOT NULL,
    CONSTRAINT journal_entry_whole_target CHECK ((target_type IS NULL) = (target_id IS NULL))
);

CREATE INDEX journal_entry_at_idx ON journal_entry (at DESC, id DESC);
CREATE INDEX journal_entry_subject_idx ON journal_entry (subject_type, subject_id);
CREATE INDEX journal_entry_target_idx ON journal_entry (target_type, target_id) WHERE target_id IS NOT NULL;
CREATE INDEX journal_entry_user_idx ON journal_entry (user_id);

-- An entry kept before the archive remembered changes counts as changed when it was added; one that does not
-- remember even that, as changed when the archive began to remember.
ALTER TABLE software ADD COLUMN modified_at timestamptz;
UPDATE software SET modified_at = created_at;
ALTER TABLE software ALTER COLUMN modified_at SET NOT NULL, ALTER COLUMN modified_at SET DEFAULT now();

ALTER TABLE software_release ADD COLUMN modified_at timestamptz;
UPDATE software_release SET modified_at = created_at;
ALTER TABLE software_release ALTER COLUMN modified_at SET NOT NULL, ALTER COLUMN modified_at SET DEFAULT now();

ALTER TABLE person ADD COLUMN modified_at timestamptz;
UPDATE person SET modified_at = created_at;
ALTER TABLE person ALTER COLUMN modified_at SET NOT NULL, ALTER COLUMN modified_at SET DEFAULT now();

ALTER TABLE "group" ADD COLUMN modified_at timestamptz;
UPDATE "group" SET modified_at = created_at;
ALTER TABLE "group" ALTER COLUMN modified_at SET NOT NULL, ALTER COLUMN modified_at SET DEFAULT now();

ALTER TABLE label ADD COLUMN modified_at timestamptz;
UPDATE label SET modified_at = created_at;
ALTER TABLE label ALTER COLUMN modified_at SET NOT NULL, ALTER COLUMN modified_at SET DEFAULT now();

ALTER TABLE event ADD COLUMN modified_at timestamptz;
UPDATE event SET modified_at = COALESCE(created_at, now());
ALTER TABLE event ALTER COLUMN modified_at SET NOT NULL, ALTER COLUMN modified_at SET DEFAULT now();

ALTER TABLE category ADD COLUMN modified_at timestamptz NOT NULL DEFAULT now();

-- Readers of the public API ask for what changed since a moment.
CREATE INDEX software_modified_at_idx ON software (modified_at);
CREATE INDEX software_release_modified_at_idx ON software_release (modified_at);
CREATE INDEX person_modified_at_idx ON person (modified_at);
CREATE INDEX group_modified_at_idx ON "group" (modified_at);
CREATE INDEX label_modified_at_idx ON label (modified_at);
CREATE INDEX event_modified_at_idx ON event (modified_at);
