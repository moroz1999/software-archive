package com.archive.backend.software.read;

import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * One node of the release file tree shown to visitors; a file that could not be read is shown without contents, marked
 * as such.
 */
public record ReleaseFileItem(
        UUID id,
        String name,
        // Bytes of the file; none for a directory, nor for a file parsed before sizes were kept.
        @Nullable Long size,
        boolean directory,
        boolean executable,
        boolean unreadable,
        List<ReleaseFileItem> children) {}
