package com.archive.backend.comment.app;

import com.archive.backend.comment.domain.CommentId;
import com.archive.backend.user.domain.Actor;

/** The author or a moderator deletes a comment with its replies. */
public record DeleteCommentCommand(Actor actor, CommentId comment) {}
