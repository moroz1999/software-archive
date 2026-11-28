package com.archive.backend.comment.domain;

/** Moves the discussion of an entry that ceases to exist to the entry replacing it. */
public interface CommentTransfers {

    void move(CommentTarget from, CommentTarget to);
}
