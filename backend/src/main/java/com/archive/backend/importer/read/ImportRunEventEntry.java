package com.archive.backend.importer.read;

import java.util.UUID;

/**
 * An event a run created.
 *
 * @param exists whether the event is still in the archive
 */
public record ImportRunEventEntry(UUID id, String title, boolean exists) implements ImportRunLogEntry {}
