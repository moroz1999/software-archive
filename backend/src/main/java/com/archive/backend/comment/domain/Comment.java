package com.archive.backend.comment.domain;

import com.archive.backend.shared.domain.ddd.AggregateRoot;
import com.archive.backend.user.domain.Actor;
import com.archive.backend.user.domain.UserId;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** A comment on an entry of the archive, or a reply to another comment (docs/domain/comments.md). */
@AggregateRoot
public final class Comment {

    private final CommentId id;
    private final CommentTarget target;
    private final @Nullable CommentId parent;
    private final UserId author;
    private CommentText text;
    private final Instant postedAt;

    private Comment(
            CommentId id,
            CommentTarget target,
            @Nullable CommentId parent,
            UserId author,
            CommentText text,
            Instant postedAt) {
        this.id = id;
        this.target = target;
        this.parent = parent;
        this.author = author;
        this.text = text;
        this.postedAt = postedAt;
    }

    public static Comment post(CommentId id, CommentTarget target, UserId author, CommentText text, Instant at) {
        return new Comment(id, target, null, author, text, at);
    }

    public static Comment restore(
            CommentId id,
            CommentTarget target,
            @Nullable CommentId parent,
            UserId author,
            CommentText text,
            Instant postedAt) {
        return new Comment(id, target, parent, author, text, postedAt);
    }

    /** A reply to this comment, in the same discussion. */
    public Comment reply(CommentId id, UserId author, CommentText text, Instant at) {
        return new Comment(id, target, this.id, author, text, at);
    }

    /** Only the author edits the text, and only while the window is open. */
    public void edit(Actor actor, CommentText text, Instant now, EditWindow window) {
        if (!author.equals(actor.signedIn())) {
            throw new CommentNotYoursException();
        }
        if (!window.isOpen(postedAt, now)) {
            throw new CommentEditTimeOverException();
        }
        this.text = text;
    }

    /** Moderators delete any comment at any time; its author, only while the window is open. */
    public void requireDeletableBy(Actor actor, Instant now, EditWindow window) {
        actor.signedIn();
        if (window.mayDelete(actor, author, postedAt, now)) {
            return;
        }
        if (!author.equals(actor.id())) {
            throw new CommentNotYoursException();
        }
        throw new CommentEditTimeOverException();
    }

    public CommentId id() {
        return id;
    }

    public CommentTarget target() {
        return target;
    }

    public @Nullable CommentId parent() {
        return parent;
    }

    public UserId author() {
        return author;
    }

    public CommentText text() {
        return text;
    }

    public Instant postedAt() {
        return postedAt;
    }
}
