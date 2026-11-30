package com.archive.backend.event.domain;

import com.archive.backend.shared.domain.Title;
import com.archive.backend.shared.domain.ddd.ValueObject;

/** The title of an event; editions of a party may share one. */
@ValueObject
public final class EventTitle extends Title {

    public EventTitle(String value) {
        super(value);
    }
}
