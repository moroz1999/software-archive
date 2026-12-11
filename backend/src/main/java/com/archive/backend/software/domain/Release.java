package com.archive.backend.software.domain;

import com.archive.backend.hardware.domain.HardwareSet;
import com.archive.backend.user.domain.AddedBy;
import java.time.Instant;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A release of software; it lives only inside its software, which keeps its hardware on its own platform
 * (docs/domain/software.md). Its hardware replaces whole groups of its software (docs/domain/hardware.md).
 */
public final class Release {

    private final ReleaseId id;
    private ReleaseContent content;
    private HardwareSet hardware;
    private final AddedBy addedBy;
    private Screenshots screenshots;
    private @Nullable ReleaseArchive archive;

    /** Who made, cracked, adapted or otherwise worked on this release (docs/domain/software.md#releases). */
    private SoftwareCredits credits;

    /** When the release was last changed (docs/domain/journal.md). */
    private Instant modifiedAt;

    public Release(
            ReleaseId id,
            ReleaseContent content,
            HardwareSet hardware,
            AddedBy addedBy,
            Screenshots screenshots,
            @Nullable ReleaseArchive archive,
            SoftwareCredits credits,
            Instant modifiedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.modifiedAt = Objects.requireNonNull(modifiedAt, "modifiedAt");
        this.content = Objects.requireNonNull(content, "content");
        this.hardware = Objects.requireNonNull(hardware, "hardware");
        this.addedBy = Objects.requireNonNull(addedBy, "addedBy");
        this.screenshots = Objects.requireNonNull(screenshots, "screenshots");
        this.archive = archive;
        this.credits = Objects.requireNonNull(credits, "credits");
    }

    public ReleaseId id() {
        return id;
    }

    public ReleaseContent content() {
        return content;
    }

    public HardwareSet hardware() {
        return hardware;
    }

    public AddedBy addedBy() {
        return addedBy;
    }

    public Screenshots screenshots() {
        return screenshots;
    }

    public @Nullable ReleaseArchive archive() {
        return archive;
    }

    public SoftwareCredits credits() {
        return credits;
    }

    public Instant modifiedAt() {
        return modifiedAt;
    }

    void changeScreenshots(Screenshots screenshots, Instant now) {
        this.screenshots = Objects.requireNonNull(screenshots, "screenshots");
        this.modifiedAt = Objects.requireNonNull(now, "now");
    }

    void edit(ReleaseContent content, HardwareSet hardware, SoftwareCredits credits, Instant now) {
        this.modifiedAt = Objects.requireNonNull(now, "now");
        this.content = Objects.requireNonNull(content, "content");
        this.hardware = Objects.requireNonNull(hardware, "hardware");
        this.credits = Objects.requireNonNull(credits, "credits");
    }

    void changeArchive(@Nullable ReleaseArchive archive) {
        this.archive = archive;
    }
}
