package com.archive.backend.comment.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.InvalidValueException;
import java.util.Objects;

/** The plain text of a comment, without the spaces around it: 2 to 5000 characters (docs/domain/comments.md). */
@ValueObject
public record CommentText(String value) {

    public static final int MIN_LENGTH = 2;
    public static final int MAX_LENGTH = 5000;

    public CommentText {
        value = Objects.requireNonNull(value, "value").strip();
        if (value.length() < MIN_LENGTH || value.length() > MAX_LENGTH) {
            throw new InvalidValueException("comment.text-invalid", "A comment is 2 to 5000 characters long.");
        }
    }
}
