package com.archive.backend.event.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import java.util.Objects;

/** What is told about an event, as written. */
@ValueObject
public record EventDescription(String value) {

    public EventDescription {
        Objects.requireNonNull(value, "value");
    }
}
