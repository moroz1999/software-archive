package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.InvalidValueException;
import java.util.Arrays;

/** The formats a manual may be in (docs/domain/software.md#manuals), each known by its code. */
@ValueObject
public enum ManualFormat {
    TXT("txt"),
    PDF("pdf"),
    DOC("doc"),
    DOCX("docx"),
    RTF("rtf"),
    DJVU("djvu"),
    ZIP("zip"),
    RAR("rar"),
    SEVEN_ZIP("7z");

    private final String code;

    ManualFormat(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static ManualFormat fromCode(String code) {
        return Arrays.stream(values())
                .filter(format -> format.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new InvalidValueException("manual.format-invalid", "The manual format is unknown."));
    }
}
