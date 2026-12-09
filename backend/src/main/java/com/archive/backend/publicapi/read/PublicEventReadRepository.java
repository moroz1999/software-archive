package com.archive.backend.publicapi.read;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;

/** Events for the public API, in the order of their ids. */
public interface PublicEventReadRepository {

    Page<EventItem> findEvents(int page, int size);

    Optional<EventEntry> findEvent(UUID id);
}
