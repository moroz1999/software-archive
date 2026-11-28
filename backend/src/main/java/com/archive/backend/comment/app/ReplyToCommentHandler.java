package com.archive.backend.comment.app;

import com.archive.backend.comment.domain.Comment;
import com.archive.backend.comment.domain.CommentId;
import com.archive.backend.comment.domain.CommentNotFoundException;
import com.archive.backend.comment.domain.CommentRepository;
import com.archive.backend.user.domain.UserId;
import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReplyToCommentHandler {

    private final CommentRepository repository;
    private final Clock clock;

    @Transactional
    public CommentId handle(ReplyToCommentCommand c) {
        UserId author = c.actor().signedIn();
        Comment parent = repository.lock(c.parent()).orElseThrow(CommentNotFoundException::new);
        Comment reply = parent.reply(new CommentId(UUID.randomUUID()), author, c.text(), clock.instant());
        repository.save(reply);
        return reply.id();
    }
}
