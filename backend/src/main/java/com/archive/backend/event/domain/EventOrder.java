package com.archive.backend.event.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.InvalidValueException;
import java.util.Arrays;

/** How the event catalog is ordered: the newest first, or by title; each known by its code. */
@ValueObject
public enum EventOrder {
    DATE("date"),
    TITLE("title");

    private final String code;

    EventOrder(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static EventOrder of(String code) {
        return Arrays.stream(values())
                .filter(order -> order.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new InvalidValueException("event.order-unknown", "Unknown order of events."));
    }
}
