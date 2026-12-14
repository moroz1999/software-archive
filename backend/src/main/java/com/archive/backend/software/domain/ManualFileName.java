package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import java.util.Objects;

/** The name of the file a manual was uploaded in, as it was: the name it is shown and downloaded under. */
@ValueObject
public record ManualFileName(String value) {

    public ManualFileName {
        Objects.requireNonNull(value, "value");
    }
}
