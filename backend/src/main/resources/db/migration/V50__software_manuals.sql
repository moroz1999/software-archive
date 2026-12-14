-- Software keeps manuals and instructions as files of their own, in their order; each file lives in the file storage
-- under its id, and the row keeps its format, the name of its original file and its size
-- (docs/domain/software.md#manuals). The ids are unique only at the end of a change: reordering moves them between
-- positions.
CREATE TABLE software_manual (
    software_id uuid        NOT NULL REFERENCES software (id) ON DELETE CASCADE,
    position    integer     NOT NULL,
    id          uuid        NOT NULL,
    format      varchar(10) NOT NULL
        CHECK (format IN ('txt', 'pdf', 'doc', 'docx', 'rtf', 'djvu', 'zip', 'rar', '7z')),
    file_name   text        NOT NULL,
    size        bigint      NOT NULL,
    PRIMARY KEY (software_id, position),
    CONSTRAINT software_manual_id_unique UNIQUE (id) DEFERRABLE INITIALLY DEFERRED
);
