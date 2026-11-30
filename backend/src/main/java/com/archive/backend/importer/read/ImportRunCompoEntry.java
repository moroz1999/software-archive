package com.archive.backend.importer.read;

import java.util.UUID;

/**
 * A compo a run created in an event.
 *
 * @param exists whether the compo is still in the archive
 */
public record ImportRunCompoEntry(UUID event, UUID id, String title, String eventTitle, boolean exists)
        implements ImportRunLogEntry {}
