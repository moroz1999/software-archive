package com.archive.backend.event.web.dto;

import java.util.UUID;

/** The id of an event, a compo or an entry just added. */
public record CreatedDto(UUID id) {}
