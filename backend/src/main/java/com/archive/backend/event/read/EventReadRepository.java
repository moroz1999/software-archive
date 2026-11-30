package com.archive.backend.event.read;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Events, compos and results as their pages show them, of every platform; names in the language given by code. */
public interface EventReadRepository {

    /** The catalog of the year, if given, and the kind, if given: newest first, or by title. */
    Page<EventCatalogItem> catalog(
            @Nullable Integer year, @Nullable String kind, boolean byTitle, Pageable pageable, String language);

    /** The years of the catalog, the latest first. */
    List<EventYear> years();

    Optional<EventDetails> event(UUID id, boolean canChange, String language);

    boolean eventExists(UUID id);

    /** Every compo by title, each with all its entries ranked by place, the unplaced last, then by work and entry. */
    List<EventCompo> eventCompos(UUID event);

    /** The compo, only under its own event. */
    Optional<CompoDetails> compo(UUID event, UUID id, boolean canChange);

    /** The results ranked by place, the unplaced last, then by work and entry. */
    Page<CompoResult> results(UUID compo, Pageable pageable, String language);

    boolean softwareExists(UUID id);

    /** Every entry of a work by event, the newest event first. */
    List<EventParticipations> participations(UUID software);
}
