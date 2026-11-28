package com.archive.backend.comment.infra;

import com.archive.backend.author.domain.AuthorId;
import com.archive.backend.comment.domain.Comment;
import com.archive.backend.comment.domain.CommentId;
import com.archive.backend.comment.domain.CommentRepository;
import com.archive.backend.comment.domain.CommentTarget;
import com.archive.backend.comment.domain.CommentTargets;
import com.archive.backend.comment.domain.CommentText;
import com.archive.backend.comment.domain.CommentTransfers;
import com.archive.backend.group.domain.GroupId;
import com.archive.backend.label.domain.LabelId;
import com.archive.backend.software.domain.ReleaseId;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.user.domain.UserId;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * The comments in the table of their own; the entry a comment is about is the one of its five columns that is filled.
 * Loading a comment locks its row until the transaction ends; deleting it deletes its replies by the cascade of the
 * table (docs/backend.md#repositories).
 */
@Repository
@RequiredArgsConstructor
public class JdbcCommentRepository implements CommentRepository, CommentTargets, CommentTransfers {

    private final JdbcClient jdbc;

    @Override
    public Optional<Comment> lock(CommentId id) {
        return jdbc.sql("""
                        SELECT id, software_id, release_id, person_id, group_id, label_id, parent_id, author_id, text,
                               posted_at
                        FROM comment WHERE id = :id FOR UPDATE""")
                .param("id", id.value())
                .query((rs, row) -> Comment.restore(
                        new CommentId(rs.getObject("id", UUID.class)),
                        targetOf(rs),
                        parentOf(rs),
                        new UserId(rs.getObject("author_id", UUID.class)),
                        new CommentText(rs.getString("text")),
                        rs.getTimestamp("posted_at").toInstant()))
                .optional();
    }

    @Override
    public void save(Comment comment) {
        CommentColumns columns = CommentColumns.of(comment.target().type().code());
        CommentId parent = comment.parent();
        jdbc.sql("""
                        INSERT INTO comment (id, %s, parent_id, author_id, text, posted_at)
                        VALUES (:id, :target, :parent, :author, :text, :postedAt)
                        ON CONFLICT (id) DO UPDATE SET text = EXCLUDED.text""".formatted(columns.column()))
                .param("id", comment.id().value())
                .param("target", comment.target().id())
                .param("parent", parent == null ? null : parent.value(), Types.OTHER)
                .param("author", comment.author().value())
                .param("text", comment.text().value())
                .param("postedAt", Timestamp.from(comment.postedAt()))
                .update();
    }

    @Override
    public void delete(Comment comment) {
        jdbc.sql("DELETE FROM comment WHERE id = :id")
                .param("id", comment.id().value())
                .update();
    }

    @Override
    public boolean exists(CommentTarget target) {
        CommentColumns columns = CommentColumns.of(target.type().code());
        // Shared lock: the entry is not deleted while its new comment is being stored.
        return !jdbc.sql("SELECT id FROM %s WHERE id = :id FOR SHARE".formatted(columns.table()))
                .param("id", target.id())
                .query(UUID.class)
                .list()
                .isEmpty();
    }

    @Override
    public void move(CommentTarget from, CommentTarget to) {
        CommentColumns source = CommentColumns.of(from.type().code());
        CommentColumns destination = CommentColumns.of(to.type().code());
        String set = source == destination
                ? "%s = :to".formatted(source.column())
                : "%s = NULL, %s = :to".formatted(source.column(), destination.column());
        jdbc.sql("UPDATE comment SET %s WHERE %s = :from".formatted(set, source.column()))
                .param("from", from.id())
                .param("to", to.id())
                .update();
    }

    private static CommentTarget targetOf(ResultSet rs) throws SQLException {
        UUID software = rs.getObject("software_id", UUID.class);
        if (software != null) {
            return CommentTarget.of(new SoftwareId(software));
        }
        UUID release = rs.getObject("release_id", UUID.class);
        if (release != null) {
            return CommentTarget.of(new ReleaseId(release));
        }
        UUID person = rs.getObject("person_id", UUID.class);
        if (person != null) {
            return CommentTarget.of(new AuthorId(person));
        }
        UUID group = rs.getObject("group_id", UUID.class);
        if (group != null) {
            return CommentTarget.of(new GroupId(group));
        }
        return CommentTarget.of(new LabelId(rs.getObject("label_id", UUID.class)));
    }

    private static @Nullable CommentId parentOf(ResultSet rs) throws SQLException {
        UUID parent = rs.getObject("parent_id", UUID.class);
        return parent == null ? null : new CommentId(parent);
    }
}
