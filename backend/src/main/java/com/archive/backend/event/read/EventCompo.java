package com.archive.backend.event.read;

import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A compo of an event under its official title, with its type if one is recorded and its entries ranked by place. */
public record EventCompo(UUID id, String title, @Nullable String type, List<EventCompoEntry> entries) {}
