package com.archive.backend.comment.read;

import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A comment of the whole archive with the entry it is about. */
public record LatestComment(UUID id, String author, Instant postedAt, String text, Target target) {

    /** The entry commented: its type code, id and title; a release also names its software. */
    public record Target(
            String type, UUID id, String title, @Nullable UUID softwareId) {}
}
