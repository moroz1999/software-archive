package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.ddd.DomainEvent;
import java.util.List;

/** Manuals are gone from the archive: their files are to be deleted once the change is stored. */
public record ManualsDiscarded(List<ManualId> manuals) implements DomainEvent {

    public ManualsDiscarded {
        manuals = List.copyOf(manuals);
    }
}
