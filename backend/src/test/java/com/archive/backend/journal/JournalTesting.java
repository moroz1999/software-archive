package com.archive.backend.journal;

import com.archive.backend.journal.domain.JournalRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

/** The moment of changes made in tests, and a journal that keeps nothing, for use cases tested without a database. */
public final class JournalTesting {

    public static final Instant NOW = Instant.parse("2026-03-04T05:06:07Z");
    public static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    public static final JournalRepository NO_JOURNAL = entry -> {};

    private JournalTesting() {}
}
