package com.archive.backend.comment.read;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** The discussions of the archive, read; an entry is named by the code of its type and its id. */
public interface CommentReadRepository {

    boolean targetExists(String type, UUID id);

    /** Every comment of the entry's discussion, replies included, oldest first. */
    List<CommentRow> thread(String type, UUID id);

    /** Every comment of the archive, newest first. */
    Page<LatestComment> latest(Pageable pageable);
}
