package com.archive.backend.event.domain.compo;

import com.archive.backend.shared.domain.ddd.ValueObject;
import java.util.Objects;
import java.util.UUID;

/** The id of one entry of a compo: a work in its results. */
@ValueObject
public record CompoEntryId(UUID value) {

    public CompoEntryId {
        Objects.requireNonNull(value, "value");
    }
}
