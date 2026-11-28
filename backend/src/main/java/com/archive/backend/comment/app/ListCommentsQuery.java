package com.archive.backend.comment.app;

import com.archive.backend.comment.domain.CommentTarget;
import com.archive.backend.user.domain.Actor;

/** The discussion of an entry, as a tree, with what the reader may do to each comment. */
public record ListCommentsQuery(Actor actor, CommentTarget target) {}
