package com.archive.backend.comment.domain;

import com.archive.backend.shared.domain.error.ForbiddenException;

/** Only its author edits a comment; only its author and moderators delete it (docs/domain/comments.md). */
public class CommentNotYoursException extends ForbiddenException {

    private static final long serialVersionUID = 1L;

    public CommentNotYoursException() {
        super("comment.not-yours", "Only the author of the comment may change it.");
    }
}
