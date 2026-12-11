package com.archive.backend.publicapi.read;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Everything the archive knows about a release: its own facts, its archive and the tree of the files in it, which is
 * absent while the archive waits for parsing.
 */
public record ReleaseEntry(
        UUID id,
        SoftwareReference software,
        @Nullable String title,
        @Nullable String version,
        String type,
        @Nullable String releaseDate,
        @Nullable String description,
        List<NamedCode> hardware,
        List<Credit> credits,
        List<Picture> pictures,
        @Nullable Archive archive,
        @Nullable ReleaseFile files,
        Instant addedAt,
        Instant modifiedAt) {

    public record Archive(String fileName, long size) {}

    /** A file or a directory of the archive; only a file has a digest. */
    public record ReleaseFile(
            UUID id,
            String name,
            boolean directory,
            boolean executable,
            boolean unreadable,
            @Nullable String md5,
            List<ReleaseFile> children) {}
}
