package com.archive.backend.comment.app;

import com.archive.backend.comment.domain.CommentId;
import com.archive.backend.comment.domain.CommentText;
import com.archive.backend.user.domain.Actor;

/** The author changes the text of their comment. */
public record EditCommentCommand(Actor actor, CommentId comment, CommentText text) {}
