package com.archive.backend.event.domain.compo;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.shared.domain.ddd.ValueObject;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** An event a new compo is added to, checked to be in the archive; only {@link KnownEvents} builds one. */
@ValueObject
public final class KnownEvent {

    private final EventId id;

    private KnownEvent(EventId id) {
        this.id = Objects.requireNonNull(id, "id");
    }

    static KnownEvent checked(EventId id) {
        return new KnownEvent(id);
    }

    public EventId id() {
        return id;
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof KnownEvent event && event.id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "KnownEvent[" + id + "]";
    }
}
