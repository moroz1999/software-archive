package com.archive.backend.comment.app;

import com.archive.backend.comment.domain.CommentTarget;
import com.archive.backend.comment.domain.CommentText;
import com.archive.backend.user.domain.Actor;

/** A signed-in user comments an entry of the archive. */
public record PostCommentCommand(Actor actor, CommentTarget target, CommentText text) {}
