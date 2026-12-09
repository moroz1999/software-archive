package com.archive.backend.software.domain;

import com.archive.backend.hardware.domain.Platform;
import com.archive.backend.shared.domain.ddd.ValueObject;
import java.util.Objects;

@ValueObject
public record ReleaseArchiveForParsing(Platform platform, ReleaseArchiveUpload upload) {

    public ReleaseArchiveForParsing {
        Objects.requireNonNull(platform, "platform");
        Objects.requireNonNull(upload, "upload");
    }
}
