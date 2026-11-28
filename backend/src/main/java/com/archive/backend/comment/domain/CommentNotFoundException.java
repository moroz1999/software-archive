package com.archive.backend.comment.domain;

import com.archive.backend.shared.domain.error.NotFoundException;

public class CommentNotFoundException extends NotFoundException {

    private static final long serialVersionUID = 1L;

    public CommentNotFoundException() {
        super("comment.not-found", "The comment does not exist.");
    }
}
