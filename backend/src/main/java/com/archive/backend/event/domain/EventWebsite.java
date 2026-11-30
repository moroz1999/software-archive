package com.archive.backend.event.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.InvalidValueException;
import java.util.Objects;

/** The official website of an event: an absolute HTTP or HTTPS address. */
@ValueObject
public record EventWebsite(String value) {

    public EventWebsite {
        Objects.requireNonNull(value, "value");
        if (!WebAddress.isAbsoluteHttp(value)) {
            throw new InvalidValueException(
                    "event.website-invalid", "A website is an absolute address over HTTP or HTTPS.");
        }
    }
}
