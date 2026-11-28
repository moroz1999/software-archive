package com.archive.backend.comment.app;

import com.archive.backend.comment.domain.Comment;
import com.archive.backend.comment.domain.CommentNotFoundException;
import com.archive.backend.comment.domain.CommentRepository;
import com.archive.backend.comment.domain.EditWindow;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Deletes a comment; its replies go with it (docs/domain/comments.md). */
@Service
@RequiredArgsConstructor
public class DeleteCommentHandler {

    private final CommentRepository repository;
    private final EditWindow window;
    private final Clock clock;

    @Transactional
    public void handle(DeleteCommentCommand c) {
        c.actor().signedIn();
        Comment comment = repository.lock(c.comment()).orElseThrow(CommentNotFoundException::new);
        comment.requireDeletableBy(c.actor(), clock.instant(), window);
        repository.delete(comment);
    }
}
