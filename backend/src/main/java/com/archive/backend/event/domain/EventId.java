package com.archive.backend.event.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** The id of an event: one edition of a demoparty, or a competition. */
@ValueObject
public record EventId(UUID value) {

    public EventId {
        Objects.requireNonNull(value, "value");
    }
}
