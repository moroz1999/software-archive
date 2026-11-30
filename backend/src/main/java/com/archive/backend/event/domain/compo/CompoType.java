package com.archive.backend.event.domain.compo;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.shared.domain.error.InvalidValueException;
import java.util.Arrays;

/**
 * The kind of competition a compo is, for comparing compos of different events under different titles; independent
 * of the categories and platforms of the works. The types of works of ZXArt, and a general compo.
 */
@ValueObject
public enum CompoType {
    GENERAL("general"),
    TWO_D_DEMO("2d_demo"),
    BASIC("basic"),
    DEMO("demo"),
    ENHANCED("enhanced"),
    INTRO("intro"),
    INTRO8("intro8"),
    INTRO16("intro16"),
    INTRO32("intro32"),
    INTRO64("intro64"),
    INTRO128("intro128"),
    INTRO256("intro256"),
    INTRO512("intro512"),
    INTRO1K("intro1k"),
    INTRO4K("intro4k"),
    INVITATION("invitation"),
    PROCEDURAL256("procedural256"),
    PROCEDURAL512("procedural512"),
    PROCEDURAL1K("procedural1k"),
    PROCEDURAL4K("procedural4k"),
    REALTIME_CODING("realtime_coding"),
    GAME("game"),
    BASIC_GAME("basic_game"),
    WILD("wild"),
    RELATED("related"),
    GRAPHICS("graphics"),
    OUT("out"),
    GRAVEDIGGER("gravedigger"),
    MUSICDISK("musicdisk"),
    UTILITY("utility"),
    ONESCENE("onescene"),
    AMIGADEMO("amigademo");

    private final String code;

    CompoType(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static CompoType of(String code) {
        return Arrays.stream(values())
                .filter(type -> type.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new InvalidValueException("compo.type-unknown", "Unknown type of compo."));
    }
}
