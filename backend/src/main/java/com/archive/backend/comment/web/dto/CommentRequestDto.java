package com.archive.backend.comment.web.dto;

import org.jspecify.annotations.Nullable;

/** The text of a comment being posted or edited. */
public record CommentRequestDto(@Nullable String text) {}
