package com.archive.backend.journal.domain;

/**
 * The entries of the journal of the archive (docs/domain/journal.md): every use case acting on an entry of the archive
 * saves what it did, in the transaction of the change. Entries are only ever added.
 */
public interface JournalRepository {

    void save(JournalEntry entry);
}
