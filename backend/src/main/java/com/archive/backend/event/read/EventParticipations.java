package com.archive.backend.event.read;

import java.util.List;

/** The compos of one event a work entered. */
public record EventParticipations(ParticipationEvent event, List<Participation> entries) {}
