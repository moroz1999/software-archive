package com.archive.backend.comment.app;

import com.archive.backend.comment.domain.Comment;
import com.archive.backend.comment.domain.CommentId;
import com.archive.backend.comment.domain.CommentRepository;
import com.archive.backend.comment.domain.CommentTarget;
import com.archive.backend.comment.domain.CommentTargets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** The comments saved, and the entries it is told exist; deleting a comment deletes its replies as the storage does. */
class InMemoryComments implements CommentRepository, CommentTargets {

    private final Set<CommentTarget> entries = new HashSet<>();
    private final Map<CommentId, Comment> saved = new LinkedHashMap<>();

    void addEntry(CommentTarget target) {
        entries.add(target);
    }

    Optional<Comment> saved(CommentId id) {
        return Optional.ofNullable(saved.get(id));
    }

    @Override
    public boolean exists(CommentTarget target) {
        return entries.contains(target);
    }

    @Override
    public Optional<Comment> lock(CommentId id) {
        return saved(id);
    }

    @Override
    public void save(Comment comment) {
        saved.put(comment.id(), comment);
    }

    @Override
    public void delete(Comment comment) {
        saved.remove(comment.id());
        saved.values().stream()
                .filter(reply -> Objects.equals(reply.parent(), comment.id()))
                .toList()
                .forEach(this::delete);
    }
}
