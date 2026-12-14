package com.archive.backend.software.domain;

import java.util.List;

/**
 * Where the files of manuals are kept, outside the database. Both calls follow the transaction they run in: a file
 * stored by a change that rolls back is deleted, a discarded one is deleted only once the change commits.
 */
public interface ManualFileRepository {

    void store(ManualId id, ManualUpload upload);

    void discard(List<ManualId> ids);
}
