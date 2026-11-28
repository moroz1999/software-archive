package com.archive.backend.comment.domain;

import com.archive.backend.shared.domain.error.RuleViolationException;

/** The author's time to edit or delete the comment is over (docs/domain/comments.md). */
public class CommentEditTimeOverException extends RuleViolationException {

    private static final long serialVersionUID = 1L;

    public CommentEditTimeOverException() {
        super("comment.edit-time-over", "The time to change the comment is over.");
    }
}
