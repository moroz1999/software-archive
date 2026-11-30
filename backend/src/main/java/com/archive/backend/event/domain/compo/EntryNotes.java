package com.archive.backend.event.domain.compo;

import com.archive.backend.shared.domain.ddd.ValueObject;
import java.util.Objects;

/** Public notes of an entry: the version entered, an exhibition, a disqualification, missing results. */
@ValueObject
public record EntryNotes(String value) {

    public EntryNotes {
        Objects.requireNonNull(value, "value");
    }
}
