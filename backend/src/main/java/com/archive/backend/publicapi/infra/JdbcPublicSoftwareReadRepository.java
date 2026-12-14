package com.archive.backend.publicapi.infra;

import static com.archive.backend.publicapi.infra.PublicSql.instant;
import static com.archive.backend.publicapi.infra.PublicSql.names;
import static com.archive.backend.publicapi.infra.PublicSql.texts;

import com.archive.backend.label.read.MainNameSql;
import com.archive.backend.publicapi.read.CategoryReference;
import com.archive.backend.publicapi.read.Credit;
import com.archive.backend.publicapi.read.Manual;
import com.archive.backend.publicapi.read.NamedCode;
import com.archive.backend.publicapi.read.Picture;
import com.archive.backend.publicapi.read.PublicSoftwareReadRepository;
import com.archive.backend.publicapi.read.ReleaseEntry;
import com.archive.backend.publicapi.read.ReleaseItem;
import com.archive.backend.publicapi.read.SoftwareEntry;
import com.archive.backend.publicapi.read.SoftwareItem;
import com.archive.backend.publicapi.read.SoftwareReference;
import com.archive.backend.software.read.ReleaseDateSql;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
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
public class JdbcPublicSoftwareReadRepository implements PublicSoftwareReadRepository {

    private static final String PLATFORM_NAMES = names("platform_name", "platform_code", "name", "s.platform_code");

    private final JdbcClient jdbc;

    @Override
    public Page<SoftwareItem> findSoftware(@Nullable String platform, @Nullable Instant since, int page, int size) {
        Map<String, Object> params = new HashMap<>();
        String from = PublicSql.changedSince("software s", "s.modified_at", since, params);
        if (platform != null) {
            from += (since == null ? " WHERE " : " AND ") + "s.platform_code = :platform";
            params.put("platform", platform);
        }
        return PublicSql.page(
                jdbc,
                "s.id, s.title, s.platform_code, " + ReleaseDateSql.of("s")
                        + " AS release_date, s.created_at, s.modified_at",
                from,
                "s.id",
                params,
                page,
                size,
                (rs, row) -> new SoftwareItem(
                        rs.getObject("id", UUID.class),
                        rs.getString("title"),
                        rs.getString("platform_code"),
                        rs.getString("release_date"),
                        instant(rs, "created_at"),
                        instant(rs, "modified_at")));
    }

    @Override
    public Optional<SoftwareEntry> findSoftware(UUID id) {
        return jdbc.sql("""
                        SELECT s.id, s.title, s.description, s.instructions, %s AS release_date, s.preservation,
                               s.platform_code, %s AS platform_names, s.lineage_kind, s.lineage_reliability,
                               s.lineage_rework, s.lineage_source, s.created_at, s.modified_at
                        FROM software s
                        WHERE s.id = :id
                        """.formatted(ReleaseDateSql.of("s"), PLATFORM_NAMES))
                .param("id", id)
                .query((rs, row) -> new SoftwareEntry(
                        id,
                        rs.getString("title"),
                        alternativeTitles(id),
                        languages(id),
                        rs.getString("description"),
                        rs.getString("instructions"),
                        rs.getString("release_date"),
                        rs.getString("preservation"),
                        new NamedCode(rs.getString("platform_code"), names(rs, "platform_names")),
                        hardware("software_hardware", "software_id", id),
                        categories(id),
                        credits("software_contribution", "software_id", id),
                        links(id),
                        compilationItems(id),
                        compilations(id),
                        new SoftwareEntry.Lineage(
                                rs.getString("lineage_kind"),
                                rs.getString("lineage_reliability"),
                                texts(rs, "lineage_rework"),
                                rs.getString("lineage_source")),
                        PublicSql.origins(jdbc, "SOFTWARE", id),
                        pictures(id),
                        manuals(id),
                        releasesOf(id),
                        instant(rs, "created_at"),
                        instant(rs, "modified_at")))
                .optional();
    }

    @Override
    public Page<ReleaseItem> findReleases(
            @Nullable UUID software, @Nullable String platform, @Nullable Instant since, int page, int size) {
        Map<String, Object> params = new HashMap<>();
        List<String> conditions = new ArrayList<>();
        if (since != null) {
            conditions.add("r.modified_at >= :since");
            params.put("since", Timestamp.from(since));
        }
        if (software != null) {
            conditions.add("r.software_id = :software");
            params.put("software", software);
        }
        if (platform != null) {
            conditions.add("s.platform_code = :platform");
            params.put("platform", platform);
        }
        String from = "software_release r JOIN software s ON s.id = r.software_id"
                + (conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions));
        return PublicSql.page(jdbc, RELEASE_ITEM, from, "r.id", params, page, size, (rs, row) -> releaseItem(rs));
    }

    @Override
    public Optional<ReleaseEntry> findRelease(UUID id) {
        return jdbc.sql("""
                        SELECT r.id, r.software_id, s.title AS software_title, r.title, r.version, r.type,
                               %s AS release_date, r.description, r.archive_file_name, r.archive_size, r.created_at,
                               r.modified_at
                        FROM software_release r
                        JOIN software s ON s.id = r.software_id
                        WHERE r.id = :id
                        """.formatted(ReleaseDateSql.of("r")))
                .param("id", id)
                .query((rs, row) -> {
                    String archive = rs.getString("archive_file_name");
                    return new ReleaseEntry(
                            id,
                            new SoftwareReference(
                                    rs.getObject("software_id", UUID.class), rs.getString("software_title")),
                            rs.getString("title"),
                            rs.getString("version"),
                            rs.getString("type"),
                            rs.getString("release_date"),
                            rs.getString("description"),
                            hardware("software_release_hardware", "release_id", id),
                            credits("software_release_contribution", "release_id", id),
                            releasePictures(id),
                            archive == null ? null : new ReleaseEntry.Archive(archive, rs.getLong("archive_size")),
                            archive == null ? null : files(id),
                            instant(rs, "created_at"),
                            instant(rs, "modified_at"));
                })
                .optional();
    }

    private static final String RELEASE_ITEM = "r.id, r.software_id, r.title, r.version, r.type, "
            + ReleaseDateSql.of("r") + " AS release_date, r.created_at, r.modified_at";

    private static ReleaseItem releaseItem(ResultSet rs) throws SQLException {
        return new ReleaseItem(
                rs.getObject("id", UUID.class),
                rs.getObject("software_id", UUID.class),
                rs.getString("title"),
                rs.getString("version"),
                rs.getString("type"),
                rs.getString("release_date"),
                instant(rs, "created_at"),
                instant(rs, "modified_at"));
    }

    private List<ReleaseItem> releasesOf(UUID software) {
        return jdbc.sql("SELECT " + RELEASE_ITEM + " FROM software_release r WHERE r.software_id = :software ORDER BY "
                        + ReleaseDateSql.order("r") + ", r.title NULLS FIRST, r.id")
                .param("software", software)
                .query((rs, row) -> releaseItem(rs))
                .list();
    }

    private List<SoftwareEntry.AlternativeTitle> alternativeTitles(UUID software) {
        return jdbc.sql("""
                        SELECT title, lang_code FROM software_alternative_titles
                        WHERE software_id = :software ORDER BY title, id
                        """)
                .param("software", software)
                .query((rs, row) ->
                        new SoftwareEntry.AlternativeTitle(rs.getString("title"), rs.getString("lang_code")))
                .list();
    }

    private List<String> languages(UUID software) {
        return jdbc.sql("SELECT language FROM software_languages WHERE software_id = :software ORDER BY language")
                .param("software", software)
                .query(String.class)
                .list();
    }

    /** The hardware in {@code table} of the owner in {@code ownerColumn}, by group, then by code. */
    private List<NamedCode> hardware(String table, String ownerColumn, UUID owner) {
        return jdbc.sql("""
                        SELECT h.code, %s AS names
                        FROM %s o
                        JOIN hardware h ON h.code = o.hardware_code
                        JOIN hardware_group g ON g.code = h.hardware_group
                        WHERE o.%s = :owner
                        ORDER BY g.position, h.code
                        """.formatted(names("hardware_name", "hardware_code", "name", "h.code"), table, ownerColumn))
                .param("owner", owner)
                .query((rs, row) -> new NamedCode(rs.getString("code"), names(rs, "names")))
                .list();
    }

    private List<CategoryReference> categories(UUID software) {
        return jdbc.sql("""
                        SELECT c.id, %s AS names
                        FROM software_category sc
                        JOIN category c ON c.id = sc.category_id
                        WHERE sc.software_id = :software
                        ORDER BY c.position, c.id
                        """.formatted(names("category_title", "category_id", "title", "c.id")))
                .param("software", software)
                .query((rs, row) -> new CategoryReference(rs.getObject("id", UUID.class), names(rs, "names")))
                .list();
    }

    /** Everyone credited in {@code table} on the owner in {@code ownerColumn}, as stored, by name. */
    private List<Credit> credits(String table, String ownerColumn, UUID owner) {
        return jdbc.sql("""
                        WITH %1$s
                        SELECT 'person' AS type, c.person_id AS id, p.main_name AS name, c.role_codes
                        FROM %2$s c JOIN named_person p ON p.person_id = c.person_id
                        WHERE c.%3$s = :owner
                        UNION ALL
                        SELECT 'group', c.group_id, g.name, c.role_codes
                        FROM %2$s c JOIN "group" g ON g.id = c.group_id
                        WHERE c.%3$s = :owner
                        UNION ALL
                        SELECT 'label', c.label_id, l.name, c.role_codes
                        FROM %2$s c JOIN label l ON l.id = c.label_id
                        WHERE c.%3$s = :owner
                        ORDER BY name, type, id
                        """.formatted(MainNameSql.PEOPLE, table, ownerColumn))
                .param("owner", owner)
                .query((rs, row) -> new Credit(
                        rs.getString("type"),
                        rs.getObject("id", UUID.class),
                        rs.getString("name"),
                        texts(rs, "role_codes")))
                .list();
    }

    private List<SoftwareEntry.Link> links(UUID software) {
        return jdbc.sql("SELECT url, type FROM software_links WHERE software_id = :software ORDER BY type, url")
                .param("software", software)
                .query((rs, row) -> new SoftwareEntry.Link(rs.getString("url"), rs.getString("type")))
                .list();
    }

    private List<SoftwareReference> compilationItems(UUID compilation) {
        return softwareReferences("""
                SELECT s.id, s.title FROM software_compilation_item i JOIN software s ON s.id = i.item_id
                WHERE i.compilation_id = :software ORDER BY s.title, s.id
                """, compilation);
    }

    private List<SoftwareReference> compilations(UUID item) {
        return softwareReferences("""
                SELECT s.id, s.title FROM software_compilation_item i JOIN software s ON s.id = i.compilation_id
                WHERE i.item_id = :software ORDER BY s.title, s.id
                """, item);
    }

    private List<SoftwareReference> softwareReferences(String sql, UUID software) {
        return jdbc.sql(sql)
                .param("software", software)
                .query((rs, row) -> new SoftwareReference(rs.getObject("id", UUID.class), rs.getString("title")))
                .list();
    }

    private List<Picture> pictures(UUID software) {
        return jdbc.sql("""
                        SELECT id, gallery, format, file_name, size FROM software_screenshot
                        WHERE software_id = :owner ORDER BY position
                        """)
                .param("owner", software)
                .query((rs, row) -> picture(rs, rs.getString("gallery")))
                .list();
    }

    private List<Manual> manuals(UUID software) {
        return jdbc.sql("""
                        SELECT id, format, file_name, size FROM software_manual
                        WHERE software_id = :owner ORDER BY position
                        """)
                .param("owner", software)
                .query((rs, row) -> new Manual(
                        rs.getObject("id", UUID.class),
                        rs.getString("format"),
                        rs.getString("file_name"),
                        rs.getLong("size")))
                .list();
    }

    /** The screenshots of a release: the only gallery a release has. */
    private List<Picture> releasePictures(UUID release) {
        return jdbc.sql("""
                        SELECT id, format, file_name, size FROM software_release_screenshot
                        WHERE release_id = :owner ORDER BY position
                        """)
                .param("owner", release)
                .query((rs, row) -> picture(rs, "screenshots"))
                .list();
    }

    private static Picture picture(ResultSet rs, String gallery) throws SQLException {
        return new Picture(
                rs.getObject("id", UUID.class),
                gallery,
                rs.getString("format"),
                rs.getString("file_name"),
                rs.getLong("size"));
    }

    /** The tree of the files of the archive of a release; none while it waits for parsing. */
    private ReleaseEntry.@Nullable ReleaseFile files(UUID release) {
        List<FileRow> rows = jdbc.sql("""
                        SELECT id, parent_id, file_name, directory, executable, unreadable, md5
                        FROM release_file
                        WHERE release_id = :release
                        ORDER BY parent_id NULLS FIRST, position
                        """)
                .param("release", release)
                .query((rs, row) -> new FileRow(
                        rs.getObject("id", UUID.class),
                        rs.getObject("parent_id", UUID.class),
                        rs.getString("file_name"),
                        rs.getBoolean("directory"),
                        rs.getBoolean("executable"),
                        rs.getBoolean("unreadable"),
                        rs.getString("md5")))
                .list();
        Map<UUID, List<FileRow>> children = new HashMap<>();
        @Nullable FileRow root = null;
        for (FileRow row : rows) {
            if (row.parent == null) {
                root = row;
            } else {
                children.computeIfAbsent(row.parent, unused -> new ArrayList<>())
                        .add(row);
            }
        }
        return root == null ? null : file(root, children);
    }

    private static ReleaseEntry.ReleaseFile file(FileRow row, Map<UUID, List<FileRow>> children) {
        return new ReleaseEntry.ReleaseFile(
                row.id,
                row.name,
                row.directory,
                row.executable,
                row.unreadable,
                row.md5,
                children.getOrDefault(row.id, List.of()).stream()
                        .map(child -> file(child, children))
                        .toList());
    }

    private record FileRow(
            UUID id,
            @Nullable UUID parent,
            String name,
            boolean directory,
            boolean executable,
            boolean unreadable,
            @Nullable String md5) {}
}
