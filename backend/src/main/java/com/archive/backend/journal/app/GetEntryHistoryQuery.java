package com.archive.backend.journal.app;

import com.archive.backend.journal.domain.EntryRef;

/** Who touched an entry, when and how. */
public record GetEntryHistoryQuery(EntryRef entry) {}
