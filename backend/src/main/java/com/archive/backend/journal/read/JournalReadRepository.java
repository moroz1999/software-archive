package com.archive.backend.journal.read;

import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** The journal as it is read: by administrators whole, by anybody per entry. */
public interface JournalReadRepository {

    /**
     * The actions, the latest first, of the users whose name holds {@code user} whatever the case, on entries of the
     * kind {@code type}; entries named in the {@code language}.
     */
    Page<JournalLine> findPage(@Nullable String user, @Nullable String type, Pageable pageable, String language);

    /** The actions done to the entry or that went to it, the latest first. */
    List<HistoryLine> findHistory(String type, UUID id);
}
