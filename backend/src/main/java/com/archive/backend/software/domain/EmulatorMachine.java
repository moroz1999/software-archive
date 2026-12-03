package com.archive.backend.software.domain;

import com.archive.backend.hardware.domain.HardwareCode;
import com.archive.backend.hardware.domain.PlatformCode;
import com.archive.backend.shared.domain.ddd.ValueObject;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * A machine the emulators of the site can be, with the kinds of files it starts (docs/domain/software.md#playing).
 * Which hardware calls for which machine: docs/domain/hardware.md#machines-of-the-emulator.
 */
@ValueObject
public enum EmulatorMachine {
    VECTOR("vector", EmulatorMachine.VECTOR_FILES),
    VECTOR_Z80("vector.z80", EmulatorMachine.VECTOR_FILES),
    BK0010("bk0010", EmulatorMachine.BK_FILES),
    BK0010_BASIC("bk0010.basic", EmulatorMachine.BK_FILES),
    BK0010_FOCAL("bk0010.focal", EmulatorMachine.FOCAL_FILES),
    BK0010_SMK512("bk0010.smk512", EmulatorMachine.BK_FILES),
    BK0011M("bk0011m", EmulatorMachine.BK_FILES),
    BK0011M_SMK512("bk0011m.smk512", EmulatorMachine.BK_FILES),
    AZBK("azbk", EmulatorMachine.BK_FILES),
    AGAT_7("agat-7", EmulatorMachine.AGAT_FILES),
    AGAT_9("agat-9", EmulatorMachine.AGAT_FILES);

    /** The surest kind first: a {@code .com} program may need the disk operating system around it. */
    private static final String VECTOR_FILES = "rom r0m vec fdd com";

    private static final String BK_FILES = "bkd img dsk cod bin";

    /** Programs in Focal often have no extension at all. */
    private static final String NO_EXTENSION = "-";

    private static final String FOCAL_FILES = "bkd img dsk foc " + NO_EXTENSION + " bin";

    /** Floppy disk images alone; sectors first, then nibbles and raw tracks. */
    private static final String AGAT_FILES = "dsk aim do po nib nic mfm hfe";

    private static final Set<String> BK_DISKS = Set.of("bkd", "img", "dsk");

    /** What lies beside a program for people, not for the program. */
    private static final Set<String> NEVER_LOADED = Set.of(
            "txt", "doc", "md", "pdf", "nfo", "diz", "url", "htm", "html", "css", "js", "json", "png", "jpg", "jpeg",
            "gif", "bmp", "wav", "mp3", "zip", "rar", "7z");

    private static final PlatformCode VECTOR_PLATFORM = new PlatformCode("vector");
    private static final PlatformCode BK_PLATFORM = new PlatformCode("bk");
    private static final PlatformCode AGAT_PLATFORM = new PlatformCode("agat");

    private final String code;
    private final String extensions;

    EmulatorMachine(String code, String extensions) {
        this.code = code;
        this.extensions = extensions;
    }

    /** The machine for software of the platform with the hardware; none for a platform that is not emulated. */
    public static Optional<EmulatorMachine> of(PlatformCode platform, Set<HardwareCode> hardware) {
        if (platform.equals(VECTOR_PLATFORM)) {
            return Optional.of(has(hardware, "z80") ? VECTOR_Z80 : VECTOR);
        }
        if (platform.equals(AGAT_PLATFORM)) {
            return Optional.of(has(hardware, "agat-7") && !has(hardware, "agat-9") ? AGAT_7 : AGAT_9);
        }
        return platform.equals(BK_PLATFORM) ? Optional.of(bkOf(hardware)) : Optional.empty();
    }

    private static EmulatorMachine bkOf(Set<HardwareCode> hardware) {
        boolean for10 = has(hardware, "bk0010") || has(hardware, "bk0010-01");
        boolean for11 = has(hardware, "bk0011") || has(hardware, "bk0011m");
        if (has(hardware, "azbk")) {
            return AZBK;
        }
        if (has(hardware, "smk512")) {
            return for10 && !for11 ? BK0010_SMK512 : BK0011M_SMK512;
        }
        if (has(hardware, "focal")) {
            return BK0010_FOCAL;
        }
        if (has(hardware, "basic")) {
            return BK0010_BASIC;
        }
        return for11 && !for10 ? BK0011M : BK0010;
    }

    private static boolean has(Set<HardwareCode> hardware, String code) {
        return hardware.contains(new HardwareCode(code));
    }

    public String code() {
        return code;
    }

    /** The place of the file among the ones the machine starts, the surest first; none for any other file. */
    public OptionalInt launchOrder(ReleaseFileName file) {
        List<String> kinds = List.of(extensions.split(" "));
        int kind = kinds.indexOf(file.extension().isEmpty() ? NO_EXTENSION : file.extension());
        if (kind < 0) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(isBk() && isInstruction(file) ? kind + kinds.size() : kind);
    }

    /** Whether the program, once started from the file, may load the other file, which lies beside it. */
    public boolean mayLoad(ReleaseFileName started, ReleaseFileName beside) {
        return isBk() && !BK_DISKS.contains(started.extension()) && !NEVER_LOADED.contains(beside.extension());
    }

    private boolean isBk() {
        return switch (this) {
            case VECTOR, VECTOR_Z80, AGAT_7, AGAT_9 -> false;
            case BK0010, BK0010_BASIC, BK0010_FOCAL, BK0010_SMK512, BK0011M, BK0011M_SMK512, AZBK -> true;
        };
    }

    /** Instructions of the BK are programs too, named after the program they explain: GAME_DOC.BIN. */
    private static boolean isInstruction(ReleaseFileName file) {
        return file.value().toLowerCase(Locale.ROOT).contains("doc");
    }
}
