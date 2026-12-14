package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import java.util.Objects;

/** A manual of software: its file is stored under its id; the name of its original file and its size are kept. */
@ValueObject
public record Manual(ManualId id, ManualFormat format, ManualFileName name, long size) {

    public Manual {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(name, "name");
    }
}
