package com.archive.backend.journal.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.InvalidValueException;
import java.util.Arrays;

/** The kinds of entries whose changes the journal keeps: those the public API gives (docs/domain/journal.md). */
@ValueObject
public enum EntryType {
    SOFTWARE("software"),
    RELEASE("release"),
    PERSON("person"),
    GROUP("group"),
    LABEL("label"),
    CATEGORY("category"),
    EVENT("event");

    private final String code;

    EntryType(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static EntryType fromCode(String code) {
        return Arrays.stream(values())
                .filter(type -> type.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new InvalidValueException(
                        "journal.entry-type-unknown", "The journal keeps no entries of this kind."));
    }
}
