package com.archive.backend.comment.infra;

import com.archive.backend.comment.read.CommentReadRepository;
import com.archive.backend.comment.read.CommentRow;
import com.archive.backend.comment.read.LatestComment;
import com.archive.backend.label.read.MainNameSql;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JdbcCommentReadRepository implements CommentReadRepository {

    private final JdbcClient jdbc;

    @Override
    public boolean targetExists(String type, UUID id) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM %s WHERE id = :id)"
                        .formatted(CommentColumns.of(type).table()))
                .param("id", id)
                .query(Boolean.class)
                .single();
    }

    @Override
    public List<CommentRow> thread(String type, UUID id) {
        return jdbc.sql("""
                        SELECT c.id, c.parent_id, c.author_id, u.name, c.posted_at, c.text
                        FROM comment c
                        JOIN app_user u ON u.id = c.author_id
                        WHERE c.%s = :id
                        ORDER BY c.posted_at, c.id""".formatted(CommentColumns.of(type).column()))
                .param("id", id)
                .query((rs, row) -> new CommentRow(
                        rs.getObject("id", UUID.class),
                        rs.getObject("parent_id", UUID.class),
                        rs.getObject("author_id", UUID.class),
                        rs.getString("name"),
                        rs.getTimestamp("posted_at").toInstant(),
                        rs.getString("text")))
                .list();
    }

    @Override
    public Page<LatestComment> latest(Pageable pageable) {
        List<LatestComment> comments = jdbc.sql("WITH " + MainNameSql.PEOPLE + ", " + MainNameSql.GROUPS + """
                        SELECT c.id, u.name, c.posted_at, c.text,
                               CASE
                                   WHEN c.software_id IS NOT NULL THEN 'software'
                                   WHEN c.release_id IS NOT NULL THEN 'release'
                                   WHEN c.person_id IS NOT NULL THEN 'author'
                                   WHEN c.group_id IS NOT NULL THEN 'group'
                                   ELSE 'label'
                               END AS target_type,
                               COALESCE(c.software_id, c.release_id, c.person_id, c.group_id, c.label_id) AS target_id,
                               COALESCE(s.title, r.title, rs.title, np.main_name, ng.main_name, l.name) AS target_title,
                               r.software_id AS release_software_id
                        FROM comment c
                        JOIN app_user u ON u.id = c.author_id
                        LEFT JOIN software s ON s.id = c.software_id
                        LEFT JOIN software_release r ON r.id = c.release_id
                        LEFT JOIN software rs ON rs.id = r.software_id
                        LEFT JOIN named_person np ON np.person_id = c.person_id
                        LEFT JOIN named_group ng ON ng.group_id = c.group_id
                        LEFT JOIN label l ON l.id = c.label_id
                        ORDER BY c.posted_at DESC, c.id DESC
                        LIMIT :size OFFSET :offset""")
                .param("size", pageable.getPageSize())
                .param("offset", pageable.getOffset())
                .query((rs, row) -> new LatestComment(
                        rs.getObject("id", UUID.class),
                        rs.getString("name"),
                        rs.getTimestamp("posted_at").toInstant(),
                        rs.getString("text"),
                        new LatestComment.Target(
                                rs.getString("target_type"),
                                rs.getObject("target_id", UUID.class),
                                rs.getString("target_title"),
                                rs.getObject("release_software_id", UUID.class))))
                .list();
        long total = jdbc.sql("SELECT count(*) FROM comment").query(Long.class).single();
        return new PageImpl<>(comments, pageable, total);
    }
}
