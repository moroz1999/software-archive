-- The discussions of the archive (docs/domain/comments.md). A comment is about exactly one entry; a reply is about the
-- entry of the comment it answers, so a whole discussion is read by its entry. Deleting the entry deletes its
-- discussion, and deleting a comment deletes the replies under it.
CREATE TABLE comment (
    id          uuid        PRIMARY KEY,
    software_id uuid        REFERENCES software (id) ON DELETE CASCADE,
    release_id  uuid        REFERENCES software_release (id) ON DELETE CASCADE,
    person_id   uuid        REFERENCES person (id) ON DELETE CASCADE,
    group_id    uuid        REFERENCES "group" (id) ON DELETE CASCADE,
    label_id    uuid        REFERENCES label (id) ON DELETE CASCADE,
    parent_id   uuid        REFERENCES comment (id) ON DELETE CASCADE,
    author_id   uuid        NOT NULL REFERENCES app_user (id),
    text        text        NOT NULL CHECK (char_length(text) BETWEEN 2 AND 5000),
    posted_at   timestamptz NOT NULL,
    CONSTRAINT comment_one_entry CHECK (num_nonnulls(software_id, release_id, person_id, group_id, label_id) = 1)
);

CREATE INDEX comment_software_idx ON comment (software_id) WHERE software_id IS NOT NULL;
CREATE INDEX comment_release_idx ON comment (release_id) WHERE release_id IS NOT NULL;
CREATE INDEX comment_person_idx ON comment (person_id) WHERE person_id IS NOT NULL;
CREATE INDEX comment_group_idx ON comment (group_id) WHERE group_id IS NOT NULL;
CREATE INDEX comment_label_idx ON comment (label_id) WHERE label_id IS NOT NULL;
CREATE INDEX comment_parent_idx ON comment (parent_id);
CREATE INDEX comment_author_idx ON comment (author_id);
CREATE INDEX comment_posted_at_idx ON comment (posted_at DESC, id);
