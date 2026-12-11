package com.archive.backend.journal.app;

import com.archive.backend.journal.domain.EntryType;
import com.archive.backend.shared.domain.Language;
import com.archive.backend.user.domain.Actor;
import com.archive.backend.user.domain.UserSearch;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Pageable;

/** A page of the journal for an administrator, of a user found by a part of their name, on entries of a kind. */
public record ListJournalQuery(
        Actor actor, @Nullable UserSearch user, @Nullable EntryType type, Pageable pageable, Language language) {}
