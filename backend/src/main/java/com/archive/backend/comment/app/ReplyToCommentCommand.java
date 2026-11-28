package com.archive.backend.comment.app;

import com.archive.backend.comment.domain.CommentId;
import com.archive.backend.comment.domain.CommentText;
import com.archive.backend.user.domain.Actor;

/** A signed-in user replies to a comment. */
public record ReplyToCommentCommand(Actor actor, CommentId parent, CommentText text) {}
