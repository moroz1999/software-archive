package com.archive.backend.comment.read;

import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A stored comment of a discussion: whose reply it is, if anyone's, and who wrote it. */
public record CommentRow(UUID id, @Nullable UUID parent, UUID authorId, String author, Instant postedAt, String text) {}
