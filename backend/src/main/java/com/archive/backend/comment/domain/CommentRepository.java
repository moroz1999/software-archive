package com.archive.backend.comment.domain;

import java.util.Optional;

/** The comments of the archive; deleting one deletes its replies. */
public interface CommentRepository {

    Optional<Comment> lock(CommentId id);

    void save(Comment comment);

    void delete(Comment comment);
}
