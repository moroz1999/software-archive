package com.archive.backend.software.domain;

import com.archive.backend.hardware.domain.HardwareCode;
import com.archive.backend.hardware.domain.PlatformCode;
import com.archive.backend.shared.domain.ddd.ValueObject;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * A machine the emulator of the site can be, known by its name in the emulator, with the kinds of files it starts
 * (docs/domain/software.md#playing).
 */
@ValueObject
public enum EmulatorMachine {
    VECTOR("vector", EmulatorMachine.VECTOR_FILES),
    VECTOR_Z80("vector.z80", EmulatorMachine.VECTOR_FILES);

    /** The surest kind first: a {@code .com} program may need the disk operating system around it. */
    private static final String VECTOR_FILES = "rom r0m vec fdd com";

    private static final PlatformCode VECTOR_PLATFORM = new PlatformCode("vector");
    private static final HardwareCode Z80 = new HardwareCode("z80");

    private final String code;
    private final String extensions;

    EmulatorMachine(String code, String extensions) {
        this.code = code;
        this.extensions = extensions;
    }

    /** The machine for software of the platform with the hardware; none for a platform that is not emulated. */
    public static Optional<EmulatorMachine> of(PlatformCode platform, Set<HardwareCode> hardware) {
        if (!platform.equals(VECTOR_PLATFORM)) {
            return Optional.empty();
        }
        return Optional.of(hardware.contains(Z80) ? VECTOR_Z80 : VECTOR);
    }

    public String code() {
        return code;
    }

    /** The place of the file's kind among the ones the machine starts, the surest first; none for any other file. */
    public OptionalInt launchOrder(ReleaseFileName file) {
        int order = List.of(extensions.split(" ")).indexOf(file.extension());
        return order < 0 ? OptionalInt.empty() : OptionalInt.of(order);
    }
}
