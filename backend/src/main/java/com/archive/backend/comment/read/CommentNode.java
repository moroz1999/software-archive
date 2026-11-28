package com.archive.backend.comment.read;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** A comment of a discussion with its replies, and what the reader may do to it. */
public record CommentNode(
        UUID id,
        String author,
        Instant postedAt,
        String text,
        boolean mayEdit,
        boolean mayDelete,
        List<CommentNode> replies) {}
