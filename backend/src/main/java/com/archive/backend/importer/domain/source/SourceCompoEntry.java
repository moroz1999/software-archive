package com.archive.backend.importer.domain.source;

import com.archive.backend.event.domain.EventTitle;
import com.archive.backend.event.domain.compo.CompoTitle;
import com.archive.backend.event.domain.compo.Placement;
import com.archive.backend.shared.domain.ddd.ValueObject;
import java.time.Year;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A result of a program as the source tells it: the party it was shown at, the compo there and its place
 * (docs/domain/imports.md#results).
 *
 * @param year the year of the party, when its title tells one
 * @param place the place in the compo, none when the source records none
 */
@ValueObject
public record SourceCompoEntry(
        EventTitle event,
        @Nullable Year year,
        CompoTitle compo,
        @Nullable Placement place) {

    public SourceCompoEntry {
        Objects.requireNonNull(event, "event");
        Objects.requireNonNull(compo, "compo");
    }
}
