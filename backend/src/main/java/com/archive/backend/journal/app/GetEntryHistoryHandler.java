package com.archive.backend.journal.app;

import com.archive.backend.journal.read.HistoryLine;
import com.archive.backend.journal.read.JournalReadRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The history of an entry for anybody: the actions done to it and those that went to it, without what they were done
 * with (docs/domain/journal.md).
 */
@Service
@RequiredArgsConstructor
public class GetEntryHistoryHandler {

    private final JournalReadRepository reads;

    @Transactional(readOnly = true)
    public List<HistoryLine> handle(GetEntryHistoryQuery q) {
        return reads.findHistory(q.entry().type().code(), q.entry().id());
    }
}
