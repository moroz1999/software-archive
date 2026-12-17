-- Every file of a parsed release file knows its size in bytes; a directory has none. Trees parsed before keep no
-- sizes until they are parsed again (docs/features/release-files.md#parsed-structure).
ALTER TABLE release_file
    ADD COLUMN size BIGINT,
    ADD CONSTRAINT release_file_size_check CHECK (size IS NULL OR (size >= 0 AND NOT directory));
