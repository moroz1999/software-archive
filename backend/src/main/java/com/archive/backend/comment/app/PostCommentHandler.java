package com.archive.backend.comment.app;

import com.archive.backend.comment.domain.Comment;
import com.archive.backend.comment.domain.CommentId;
import com.archive.backend.comment.domain.CommentRepository;
import com.archive.backend.comment.domain.CommentTargets;
import com.archive.backend.user.domain.UserId;
import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PostCommentHandler {

    private final CommentRepository repository;
    private final CommentTargets targets;
    private final Clock clock;

    @Transactional
    public CommentId handle(PostCommentCommand c) {
        UserId author = c.actor().signedIn();
        if (!targets.exists(c.target())) {
            throw c.target().notFound();
        }
        Comment comment = Comment.post(new CommentId(UUID.randomUUID()), c.target(), author, c.text(), clock.instant());
        repository.save(comment);
        return comment.id();
    }
}
