package com.archive.backend.journal.infra;

import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.JournalEntry;
import com.archive.backend.journal.domain.JournalRepository;
import java.sql.Timestamp;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Writes the actions of users to the journal table, in the transaction of the change. */
@Repository
@RequiredArgsConstructor
class JdbcJournalRepository implements JournalRepository {

    private final JdbcClient jdbc;

    @Override
    public void save(JournalEntry entry) {
        EntryRef target = entry.target();
        jdbc.sql("""
                        INSERT INTO journal_entry
                            (at, user_id, action, subject_type, subject_id, target_type, target_id, parameters)
                        VALUES (:at, :user, :action, :subjectType, :subjectId, :targetType, :targetId,
                                CAST(:parameters AS jsonb))""")
                .param("at", Timestamp.from(entry.at()))
                .param("user", entry.actor().signedIn().value())
                .param("action", entry.action().code())
                .param("subjectType", entry.subject().type().code())
                .param("subjectId", entry.subject().id())
                .param("targetType", target == null ? null : target.type().code())
                .param("targetId", target == null ? null : target.id())
                .param("parameters", CommandParameters.of(entry.parameters()).toString())
                .update();
    }
}
