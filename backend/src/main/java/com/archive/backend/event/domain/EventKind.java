package com.archive.backend.event.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.InvalidValueException;
import java.util.Arrays;

/** What an event is: a demoparty or a competition on its own, each known by its code. */
@ValueObject
public enum EventKind {
    DEMOPARTY("demoparty"),
    COMPETITION("competition");

    private final String code;

    EventKind(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static EventKind of(String code) {
        return Arrays.stream(values())
                .filter(kind -> kind.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new InvalidValueException("event.kind-unknown", "Unknown kind of event."));
    }
}
