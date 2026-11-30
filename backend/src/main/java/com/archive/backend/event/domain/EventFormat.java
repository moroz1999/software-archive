package com.archive.backend.event.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.InvalidValueException;
import java.util.Arrays;

/** Whether an event was held at a venue or online, each known by its code; independent of its kind. */
@ValueObject
public enum EventFormat {
    PHYSICAL("physical"),
    ONLINE("online");

    private final String code;

    EventFormat(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static EventFormat of(String code) {
        return Arrays.stream(values())
                .filter(format -> format.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new InvalidValueException("event.format-unknown", "Unknown format of event."));
    }
}
