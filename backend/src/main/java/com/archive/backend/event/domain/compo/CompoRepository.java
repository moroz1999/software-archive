package com.archive.backend.event.domain.compo;

import com.archive.backend.event.domain.EventId;
import java.util.Optional;

/** The compos of the archive with their entries; loading one locks it until the transaction ends. */
public interface CompoRepository {

    /** The compo, only under its own event. */
    Optional<Compo> lock(EventId event, CompoId id);

    void save(Compo compo);

    void delete(Compo compo);
}
