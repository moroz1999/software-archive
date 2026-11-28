package com.archive.backend.comment.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.user.domain.Actor;
import com.archive.backend.user.domain.UserId;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** How long after posting the author may still edit and delete a comment (docs/domain/comments.md). */
@ValueObject
public record EditWindow(Duration value) {

    public EditWindow {
        Objects.requireNonNull(value, "value");
    }

    /** Whether the actor may edit a comment of the author posted at that moment: only the author, within the window. */
    public boolean mayEdit(Actor actor, UserId author, Instant postedAt, Instant now) {
        return author.equals(actor.id()) && isOpen(postedAt, now);
    }

    /**
     * Whether the actor may delete a comment of the author posted at that moment: the author within the window,
     * moderators at any time.
     */
    public boolean mayDelete(Actor actor, UserId author, Instant postedAt, Instant now) {
        return actor.mayModerateComments() || mayEdit(actor, author, postedAt, now);
    }

    /** Whether the time to change a comment posted at that moment is still running. */
    public boolean isOpen(Instant postedAt, Instant now) {
        return now.isBefore(postedAt.plus(value));
    }
}
