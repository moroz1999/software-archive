package com.archive.backend.comment.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import java.util.Objects;
import java.util.UUID;

@ValueObject
public record CommentId(UUID value) {

    public CommentId {
        Objects.requireNonNull(value, "value");
    }
}
