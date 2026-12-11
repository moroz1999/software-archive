package com.archive.backend.journal.app;

import com.archive.backend.journal.domain.EntryType;
import com.archive.backend.journal.read.JournalLine;
import com.archive.backend.journal.read.JournalReadRepository;
import com.archive.backend.user.domain.UserSearch;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The journal with what every action was done with, for administrators only (docs/domain/journal.md). */
@Service
@RequiredArgsConstructor
public class ListJournalHandler {

    private final JournalReadRepository reads;

    @Transactional(readOnly = true)
    public Page<JournalLine> handle(ListJournalQuery q) {
        q.actor().requireAllowed(q.actor().mayReadJournal());
        UserSearch user = q.user();
        EntryType type = q.type();
        return reads.findPage(
                user == null ? null : user.value(),
                type == null ? null : type.code(),
                q.pageable(),
                q.language().code());
    }
}
