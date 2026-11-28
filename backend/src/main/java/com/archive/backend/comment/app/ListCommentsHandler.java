package com.archive.backend.comment.app;

import com.archive.backend.comment.domain.EditWindow;
import com.archive.backend.comment.read.CommentNode;
import com.archive.backend.comment.read.CommentReadRepository;
import com.archive.backend.comment.read.CommentRow;
import com.archive.backend.user.domain.UserId;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The discussion of an entry as a tree, replies under what they answer, each in the order posted. */
@Service
@RequiredArgsConstructor
public class ListCommentsHandler {

    private final CommentReadRepository repository;
    private final EditWindow window;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<CommentNode> handle(ListCommentsQuery q) {
        String type = q.target().type().code();
        if (!repository.targetExists(type, q.target().id())) {
            throw q.target().notFound();
        }
        List<CommentRow> rows = repository.thread(type, q.target().id());
        Map<UUID, List<CommentRow>> replies = new HashMap<>();
        List<CommentRow> roots = new ArrayList<>();
        for (CommentRow row : rows) {
            UUID parent = row.parent();
            if (parent == null) {
                roots.add(row);
            } else {
                replies.computeIfAbsent(parent, key -> new ArrayList<>()).add(row);
            }
        }
        Instant now = clock.instant();
        return roots.stream().map(row -> node(row, replies, q, now)).toList();
    }

    private CommentNode node(CommentRow row, Map<UUID, List<CommentRow>> replies, ListCommentsQuery q, Instant now) {
        UserId author = new UserId(row.authorId());
        return new CommentNode(
                row.id(),
                row.author(),
                row.postedAt(),
                row.text(),
                window.mayEdit(q.actor(), author, row.postedAt(), now),
                window.mayDelete(q.actor(), author, row.postedAt(), now),
                replies.getOrDefault(row.id(), List.of()).stream()
                        .map(reply -> node(reply, replies, q, now))
                        .toList());
    }
}
