package com.archive.backend.comment.web.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** A comment of a discussion with its replies; whether the reader may edit and delete it. */
public record CommentDto(
        UUID id,
        String author,
        Instant postedAt,
        String text,
        boolean mayEdit,
        boolean mayDelete,
        List<CommentDto> replies) {}
