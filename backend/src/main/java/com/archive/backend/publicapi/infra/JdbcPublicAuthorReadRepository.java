package com.archive.backend.publicapi.infra;

import static com.archive.backend.publicapi.infra.PublicSql.instant;
import static com.archive.backend.publicapi.infra.PublicSql.texts;

import com.archive.backend.label.read.MainNameSql;
import com.archive.backend.publicapi.read.GroupEntry;
import com.archive.backend.publicapi.read.LabelEntry;
import com.archive.backend.publicapi.read.ListedAuthor;
import com.archive.backend.publicapi.read.PersonEntry;
import com.archive.backend.publicapi.read.PublicAuthorReadRepository;
import com.archive.backend.publicapi.read.Reference;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JdbcPublicAuthorReadRepository implements PublicAuthorReadRepository {

    private final JdbcClient jdbc;

    @Override
    public Page<ListedAuthor> findPeople(@Nullable Instant since, int page, int size) {
        Map<String, Object> params = new HashMap<>();
        return PublicSql.page(
                jdbc,
                "p.id, p.name, p.created_at, p.modified_at",
                PublicSql.changedSince("(WITH " + MainNameSql.PEOPLE + """
                                SELECT np.person_id AS id, np.main_name AS name, o.created_at, o.modified_at
                                FROM named_person np JOIN person o ON o.id = np.person_id) p""", "p.modified_at", since, params),
                "p.id",
                params,
                page,
                size,
                (rs, row) -> listed(rs));
    }

    @Override
    public Optional<PersonEntry> findPerson(UUID id) {
        return jdbc.sql("WITH " + MainNameSql.PEOPLE + """
                        SELECT p.person_id AS id, p.main_name AS name, p.real_name, p.notes, o.created_at,
                               o.modified_at
                        FROM named_person p JOIN person o ON o.id = p.person_id
                        WHERE p.person_id = :id
                        """)
                .param("id", id)
                .query((rs, row) -> new PersonEntry(
                        id,
                        rs.getString("name"),
                        rs.getString("real_name"),
                        rs.getString("notes"),
                        personLabels(id),
                        references("""
                                SELECT DISTINCT g.id, g.name FROM group_member m JOIN "group" g ON g.id = m.group_id
                                WHERE m.person_id = :id
                                   OR m.label_id IN (SELECT l.id FROM label l WHERE l.person_id = :id)
                                ORDER BY g.name, g.id
                                """, id),
                        PublicSql.locations(jdbc, "PERSON", id),
                        PublicSql.origins(jdbc, "AUTHOR", id),
                        instant(rs, "created_at"),
                        instant(rs, "modified_at")))
                .optional();
    }

    @Override
    public Page<ListedAuthor> findGroups(@Nullable Instant since, int page, int size) {
        Map<String, Object> params = new HashMap<>();
        return PublicSql.page(
                jdbc,
                "g.id, g.name, g.created_at, g.modified_at",
                PublicSql.changedSince("\"group\" g", "g.modified_at", since, params),
                "g.id",
                params,
                page,
                size,
                (rs, row) -> listed(rs));
    }

    @Override
    public Optional<GroupEntry> findGroup(UUID id) {
        return jdbc.sql("SELECT g.id, g.name, g.notes, g.created_at, g.modified_at FROM \"group\" g WHERE g.id = :id")
                .param("id", id)
                .query((rs, row) -> new GroupEntry(
                        id,
                        rs.getString("name"),
                        rs.getString("notes"),
                        jdbc.sql("""
                                        SELECT group_type_code FROM group_group_type
                                        WHERE group_id = :id ORDER BY group_type_code
                                        """).param("id", id).query(String.class).list(),
                        references("SELECT l.id, l.name FROM label l WHERE l.group_id = :id ORDER BY l.name, l.id", id),
                        members(id),
                        references("""
                                SELECT g.id, g.name FROM group_member_group m JOIN "group" g ON g.id = m.member_group_id
                                WHERE m.group_id = :id ORDER BY g.name, g.id
                                """, id),
                        references("""
                                SELECT g.id, g.name FROM group_member_group m JOIN "group" g ON g.id = m.group_id
                                WHERE m.member_group_id = :id ORDER BY g.name, g.id
                                """, id),
                        PublicSql.locations(jdbc, "GROUP", id),
                        PublicSql.origins(jdbc, "GROUP", id),
                        instant(rs, "created_at"),
                        instant(rs, "modified_at")))
                .optional();
    }

    @Override
    public Page<ListedAuthor> findLabels(@Nullable Instant since, int page, int size) {
        Map<String, Object> params = new HashMap<>();
        return PublicSql.page(
                jdbc,
                "l.id, l.name, l.created_at, l.modified_at",
                PublicSql.changedSince("label l", "l.modified_at", since, params),
                "l.id",
                params,
                page,
                size,
                (rs, row) -> listed(rs));
    }

    @Override
    public Optional<LabelEntry> findLabel(UUID id) {
        return jdbc.sql("WITH " + MainNameSql.PEOPLE + """
                        SELECT l.id, l.name, l.is_display_name, l.created_at, l.modified_at,
                               l.person_id, p.main_name AS person_name, l.group_id, g.name AS group_name
                        FROM label l
                        LEFT JOIN named_person p ON p.person_id = l.person_id
                        LEFT JOIN "group" g ON g.id = l.group_id
                        WHERE l.id = :id
                        """)
                .param("id", id)
                .query((rs, row) -> new LabelEntry(
                        id,
                        rs.getString("name"),
                        owner(rs),
                        rs.getBoolean("is_display_name"),
                        references("""
                                SELECT DISTINCT g.id, g.name FROM group_member m JOIN "group" g ON g.id = m.group_id
                                WHERE m.label_id = :id ORDER BY g.name, g.id
                                """, id),
                        PublicSql.locations(jdbc, "LABEL", id),
                        PublicSql.origins(jdbc, "LABEL", id),
                        instant(rs, "created_at"),
                        instant(rs, "modified_at")))
                .optional();
    }

    private static LabelEntry.@Nullable Owner owner(ResultSet rs) throws SQLException {
        UUID person = rs.getObject("person_id", UUID.class);
        if (person != null) {
            return new LabelEntry.Owner("person", person, rs.getString("person_name"));
        }
        UUID group = rs.getObject("group_id", UUID.class);
        return group == null ? null : new LabelEntry.Owner("group", group, rs.getString("group_name"));
    }

    private List<PersonEntry.PersonLabel> personLabels(UUID person) {
        return jdbc.sql("""
                        SELECT id, name, COALESCE(is_display_name, FALSE) AS display_name FROM label
                        WHERE person_id = :id
                        ORDER BY display_name DESC, lower(name), id
                        """)
                .param("id", person)
                .query((rs, row) -> new PersonEntry.PersonLabel(
                        rs.getObject("id", UUID.class), rs.getString("name"), rs.getBoolean("display_name")))
                .list();
    }

    /** The members of a group: people as they are, labels with the person each belongs to, if known. */
    private List<GroupEntry.Member> members(UUID group) {
        return jdbc.sql("WITH " + MainNameSql.PEOPLE + """
                        SELECT COALESCE(m.person_id, l.person_id) AS person_id, p.main_name AS person_name,
                               l.id AS label_id, l.name AS label_name, m.role_codes
                        FROM group_member m
                        LEFT JOIN label l ON l.id = m.label_id
                        LEFT JOIN named_person p ON p.person_id = COALESCE(m.person_id, l.person_id)
                        WHERE m.group_id = :id
                        ORDER BY COALESCE(l.name, p.main_name), m.id
                        """)
                .param("id", group)
                .query((rs, row) -> {
                    UUID person = rs.getObject("person_id", UUID.class);
                    UUID label = rs.getObject("label_id", UUID.class);
                    return new GroupEntry.Member(
                            person == null ? null : new Reference(person, rs.getString("person_name")),
                            label == null ? null : new Reference(label, rs.getString("label_name")),
                            texts(rs, "role_codes"));
                })
                .list();
    }

    private List<Reference> references(String sql, UUID id) {
        return jdbc.sql(sql)
                .param("id", id)
                .query((rs, row) -> new Reference(rs.getObject("id", UUID.class), rs.getString("name")))
                .list();
    }

    private static ListedAuthor listed(ResultSet rs) throws SQLException {
        return new ListedAuthor(
                rs.getObject("id", UUID.class),
                rs.getString("name"),
                instant(rs, "created_at"),
                instant(rs, "modified_at"));
    }
}
