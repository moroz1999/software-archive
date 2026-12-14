package com.archive.backend.software.infra;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "software")
@Data
public class SoftwareEntity {
    /**
     * Assigned by the domain, never generated.
     */
    @Id
    private UUID id;

    @Column(nullable = false)
    private String title;

    private @Nullable String description;

    private @Nullable String instructions;

    @Column(nullable = false)
    private String preservation = "unknown";

    @Column(name = "lineage_kind")
    private @Nullable String lineageKind;

    @Column(name = "lineage_reliability")
    private @Nullable String lineageReliability;

    /** The codes of the rework, in the order of the list of the domain. */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "lineage_rework", columnDefinition = "text[]", nullable = false)
    private List<String> lineageRework = new ArrayList<>();

    @Column(name = "lineage_source")
    private @Nullable String lineageSource;

    /**
     * Set by the database default.
     */
    @Column(name = "created_at", columnDefinition = "timestamptz", insertable = false, updatable = false)
    private Instant createdAt;

    /** When it was last changed: written by the domain (docs/domain/journal.md). */
    @Column(name = "modified_at", columnDefinition = "timestamptz", nullable = false)
    private Instant modifiedAt;

    @Column(name = "release_year")
    private @Nullable Integer releaseYear;

    @Column(name = "release_day")
    private @Nullable LocalDate releaseDay;

    @Column(name = "platform_code", nullable = false)
    private String platformCode;

    /** Who added it; the database forgets them once their account is gone, so it is never written back. */
    @Column(name = "added_by", updatable = false)
    private @Nullable UUID addedBy;

    /**
     * The base hardware the software is released for.
     */
    @ElementCollection
    @CollectionTable(name = "software_hardware", joinColumns = @JoinColumn(name = "software_id"))
    @Column(name = "hardware_code")
    private Set<String> hardware = new HashSet<>();

    /**
     * The categories the software is in.
     */
    @ElementCollection
    @CollectionTable(name = "software_category", joinColumns = @JoinColumn(name = "software_id"))
    @Column(name = "category_id")
    private Set<UUID> categories = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "software_compilation_item", joinColumns = @JoinColumn(name = "compilation_id"))
    @Column(name = "item_id", nullable = false)
    private Set<UUID> compilationItems = new HashSet<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "software_id", nullable = false)
    private List<SoftwareReleaseEntity> releases = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "software_id", nullable = false)
    private List<SoftwareCreditEntity> credits = new ArrayList<>();

    /** The pictures of every gallery, the galleries one after another, each in its order. */
    @ElementCollection
    @CollectionTable(name = "software_screenshot", joinColumns = @JoinColumn(name = "software_id"))
    @OrderColumn(name = "position")
    private List<SoftwarePictureRow> screenshots = new ArrayList<>();

    /** The manuals, in their order. */
    @ElementCollection
    @CollectionTable(name = "software_manual", joinColumns = @JoinColumn(name = "software_id"))
    @OrderColumn(name = "position")
    private List<ManualRow> manuals = new ArrayList<>();
}
