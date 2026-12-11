package com.archive.backend.journal.domain;

import com.archive.backend.shared.domain.ddd.AggregateRoot;
import com.archive.backend.user.domain.Actor;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One action of a user: who did it and when, what it was, the entry it was done to, the entry it went to, if any, and
 * the command it was done with, written as it was given (docs/domain/journal.md). An aggregate of its own: knowing who
 * changed what is part of keeping an archive; it holds no other entity and, once written, never changes, and no entry
 * depends on another.
 */
@AggregateRoot
public record JournalEntry(
        Actor actor,
        Instant at,
        JournalAction action,
        EntryRef subject,
        @Nullable EntryRef target,
        Object parameters) {

    public JournalEntry {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(parameters, "parameters");
    }

    /** An action done to an entry alone. */
    public static JournalEntry of(Actor actor, Instant at, JournalAction action, EntryRef subject, Object parameters) {
        return new JournalEntry(actor, at, action, subject, null, parameters);
    }

    /** An action done to an entry that went to another one. */
    public static JournalEntry of(
            Actor actor, Instant at, JournalAction action, EntryRef subject, EntryRef target, Object parameters) {
        return new JournalEntry(actor, at, action, subject, target, parameters);
    }
}
