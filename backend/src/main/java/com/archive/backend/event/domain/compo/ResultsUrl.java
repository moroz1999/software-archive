package com.archive.backend.event.domain.compo;

import com.archive.backend.event.domain.WebAddress;
import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.InvalidValueException;
import java.util.Objects;

/** Where the published results of a compo are, for verification: an absolute HTTP or HTTPS address. */
@ValueObject
public record ResultsUrl(String value) {

    public ResultsUrl {
        Objects.requireNonNull(value, "value");
        if (!WebAddress.isAbsoluteHttp(value)) {
            throw new InvalidValueException(
                    "compo.results-url-invalid", "A results source is an absolute address over HTTP or HTTPS.");
        }
    }
}
