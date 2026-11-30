package com.archive.backend.importer.domain.source;

import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.EventTitle;
import com.archive.backend.event.domain.compo.CompoId;
import com.archive.backend.event.domain.compo.CompoTitle;
import com.archive.backend.software.domain.SoftwareId;
import java.util.List;

/**
 * The events and compos of the archive a result a source tells may belong to, and whether software has results already
 * (docs/domain/imports.md#results). Titles are compared by their letters and digits alone, whatever their case.
 */
public interface MatchingEvents {

    /** The events of that title. */
    List<EventId> events(EventTitle title);

    /** The compos of the event of that title. */
    List<CompoId> compos(EventId event, CompoTitle title);

    /** Whether the software is entered in any compo. */
    boolean hasResults(SoftwareId software);
}
