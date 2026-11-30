package com.archive.backend.event.domain.compo;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.InvalidValueException;

/** A recorded place in the results: 1 is first; equal places and gaps are kept as the results give them. */
@ValueObject
public record Placement(int value) {

    public Placement {
        if (value < 1) {
            throw new InvalidValueException("compo.place-invalid", "A place is 1 or more.");
        }
    }
}
