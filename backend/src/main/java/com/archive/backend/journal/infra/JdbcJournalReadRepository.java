package com.archive.backend.journal.infra;

import com.archive.backend.category.read.CategoryTitleSql;
import com.archive.backend.journal.read.HistoryLine;
import com.archive.backend.journal.read.JournalLine;
import com.archive.backend.journal.read.JournalReadRepository;
import com.archive.backend.journal.read.JournaledEntry;
import com.archive.backend.label.read.MainNameSql;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The journal read with plain SQL, the entries it names under their names of now. */
@Repository
@RequiredArgsConstructor
class JdbcJournalReadRepository implements JournalReadRepository {

    private static final String USER_NAME = "(SELECT u.name FROM app_user u WHERE u.id = j.user_id)";
    private static final String ORDER = "ORDER BY j.at DESC, j.id DESC";

    private final JdbcClient jdbc;

    @Override
    public Page<JournalLine> findPage(
            @Nullable String user, @Nullable String type, Pageable pageable, String language) {
        List<String> conditions = new ArrayList<>();
        if (user != null) {
            // strpos takes the search as text: % and _ are not wildcards.
            conditions.add("strpos(lower(" + USER_NAME + "), lower(:user)) > 0");
        }
        if (type != null) {
            conditions.add("j.subject_type = :type");
        }
        String where = conditions.isEmpty() ? "" : "WHERE " + String.join(" AND ", conditions);
        long total = filtered(jdbc.sql("SELECT count(*) FROM journal_entry j " + where), user, type)
                .query(Long.class)
                .single();
        List<JournalLine> lines = filtered(
                        jdbc.sql("WITH " + MainNameSql.PEOPLE
                                + """
                                SELECT j.at, %s AS user_name, j.action, j.subject_type, j.subject_id,
                                       %s AS subject_title, j.target_type, j.target_id, %s AS target_title,
                                       j.parameters::text AS parameters
                                FROM journal_entry j
                                %s
                                %s
                                LIMIT :limit OFFSET :offset""".formatted(
                                                USER_NAME,
                                                title("j.subject_type", "j.subject_id"),
                                                title("j.target_type", "j.target_id"),
                                                where,
                                                ORDER)),
                        user,
                        type)
                .param("language", language)
                .param("limit", pageable.getPageSize())
                .param("offset", pageable.getOffset())
                .query(JdbcJournalReadRepository::toLine)
                .list();
        return new PageImpl<>(lines, pageable, total);
    }

    @Override
    public List<HistoryLine> findHistory(String type, UUID id) {
        return jdbc.sql("""
                        SELECT j.at, %s AS user_name, j.action
                        FROM journal_entry j
                        WHERE (j.subject_type = :type AND j.subject_id = :id)
                           OR (j.target_type = :type AND j.target_id = :id)
                        %s""".formatted(USER_NAME, ORDER))
                .param("type", type)
                .param("id", id)
                .query((row, n) -> new HistoryLine(
                        row.getTimestamp("at").toInstant(), row.getString("user_name"), row.getString("action")))
                .list();
    }

    /** The name now of the entry of the kind {@code type} and the id {@code id}, SQL expressions; NULL once deleted. */
    private static String title(String type, String id) {
        return """
                CASE %1$s
                    WHEN 'software' THEN (SELECT s.title FROM software s WHERE s.id = %2$s)
                    WHEN 'release' THEN (SELECT COALESCE(r.title, s.title) FROM software_release r
                                         JOIN software s ON s.id = r.software_id WHERE r.id = %2$s)
                    WHEN 'person' THEN (SELECT np.main_name FROM named_person np WHERE np.person_id = %2$s)
                    WHEN 'group' THEN (SELECT g.name FROM "group" g WHERE g.id = %2$s)
                    WHEN 'label' THEN (SELECT l.name FROM label l WHERE l.id = %2$s)
                    WHEN 'category' THEN (SELECT %3$s FROM category c WHERE c.id = %2$s)
                    WHEN 'event' THEN (SELECT e.name FROM event e WHERE e.id = %2$s)
                END""".formatted(type, id, CategoryTitleSql.of("c.id"));
    }

    private static JdbcClient.StatementSpec filtered(
            JdbcClient.StatementSpec statement, @Nullable String user, @Nullable String type) {
        JdbcClient.StatementSpec spec = user == null ? statement : statement.param("user", user);
        return type == null ? spec : spec.param("type", type);
    }

    private static JournalLine toLine(ResultSet row, int n) throws SQLException {
        String targetType = row.getString("target_type");
        return new JournalLine(
                row.getTimestamp("at").toInstant(),
                row.getString("user_name"),
                row.getString("action"),
                new JournaledEntry(
                        row.getString("subject_type"),
                        row.getObject("subject_id", UUID.class),
                        row.getString("subject_title")),
                targetType == null
                        ? null
                        : new JournaledEntry(
                                targetType, row.getObject("target_id", UUID.class), row.getString("target_title")),
                row.getString("parameters"));
    }
}
