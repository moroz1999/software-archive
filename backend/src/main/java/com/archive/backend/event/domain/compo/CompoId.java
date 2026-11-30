package com.archive.backend.event.domain.compo;

import com.archive.backend.shared.domain.ddd.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** The id of a compo of an event. */
@ValueObject
public record CompoId(UUID value) {

    public CompoId {
        Objects.requireNonNull(value, "value");
    }
}
