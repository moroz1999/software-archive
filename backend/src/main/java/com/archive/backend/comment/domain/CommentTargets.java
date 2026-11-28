package com.archive.backend.comment.domain;

/** The entries of the archive comments are left on. */
public interface CommentTargets {

    boolean exists(CommentTarget target);
}
