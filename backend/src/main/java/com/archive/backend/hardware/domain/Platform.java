package com.archive.backend.hardware.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.InvalidValueException;
import java.util.Arrays;

/**
 * The platforms of the archive (docs/domain/hardware.md#platform): a fixed set, each known by its code. The database
 * keeps the same platforms with their names in the site languages; a new platform comes with a release of the code and
 * the migration that names it.
 */
@ValueObject
public enum Platform {
    VECTOR("vector"),
    BK("bk"),
    AGAT("agat"),
    MSX("msx"),
    SPECIALIST("specialist"),
    RK("rk"),
    ORION("orion"),
    PK8000("pk8000"),
    KORVET("korvet"),
    LVIV("lviv"),
    OKEAN("okean"),
    BASHKIRIA("bashkiria"),
    XT("xt");

    private final String code;

    Platform(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static Platform fromCode(String code) {
        return Arrays.stream(values())
                .filter(platform -> platform.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new InvalidValueException("platform.unknown", "The archive has no such platform."));
    }
}
