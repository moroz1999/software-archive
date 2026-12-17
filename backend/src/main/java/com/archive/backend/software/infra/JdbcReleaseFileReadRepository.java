package com.archive.backend.software.infra;

import com.archive.backend.software.read.ReleaseFileItem;
import com.archive.backend.software.read.ReleaseFileReadRepository;
import com.archive.backend.software.read.ReleaseFileStep;
import com.archive.backend.software.read.ReleaseFiles;
import com.archive.backend.software.read.SoftwareReleaseFiles;
import com.archive.backend.software.read.StoredReleaseFile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JdbcReleaseFileReadRepository implements ReleaseFileReadRepository, SoftwareReleaseFiles {

    private final JdbcClient jdbc;

    /** The release and its whole tree in one read: a release without a tree comes as one row with no file. */
    @Override
    public Optional<ReleaseFiles> find(UUID softwareId, UUID releaseId) {
        List<Row> rows = jdbc.sql("""
                        SELECT r.archive_id IS NOT NULL AS archive,
                               f.id, f.parent_id, f.file_name, f.size, f.directory, f.executable, f.unreadable
                        FROM software_release r
                        LEFT JOIN release_file f ON f.release_id = r.id
                        WHERE r.id = :release AND r.software_id = :software
                        ORDER BY f.parent_id NULLS FIRST, f.position
                        """)
                .param("release", releaseId)
                .param("software", softwareId)
                .query((rs, row) -> new Row(
                        rs.getBoolean("archive"),
                        rs.getObject("id", UUID.class),
                        rs.getObject("parent_id", UUID.class),
                        rs.getString("file_name"),
                        rs.getObject("size", Long.class),
                        rs.getBoolean("directory"),
                        rs.getBoolean("executable"),
                        rs.getBoolean("unreadable")))
                .list();
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        Map<UUID, List<Row>> children = new HashMap<>();
        @Nullable Row root = null;
        for (Row row : rows) {
            if (row.id == null) {
                continue;
            }
            if (row.parent == null) {
                root = row;
            } else {
                children.computeIfAbsent(row.parent, unused -> new ArrayList<>())
                        .add(row);
            }
        }
        return Optional.of(new ReleaseFiles(rows.getFirst().archive, root == null ? null : toItem(root, children)));
    }

    @Override
    public List<ReleaseFileStep> findWay(UUID releaseId, UUID fileId) {
        return jdbc.sql("""
                        WITH RECURSIVE way AS (
                            SELECT f.parent_id, f.file_name, f.directory, 0 AS height
                            FROM release_file f
                            WHERE f.id = :file AND f.release_id = :release
                            UNION ALL
                            SELECT p.parent_id, p.file_name, p.directory, way.height + 1
                            FROM release_file p
                            JOIN way ON way.parent_id = p.id
                        )
                        SELECT file_name, directory FROM way ORDER BY height DESC
                        """)
                .param("file", fileId)
                .param("release", releaseId)
                .query((rs, row) -> new ReleaseFileStep(rs.getString("file_name"), rs.getBoolean("directory")))
                .list();
    }

    @Override
    public Map<UUID, List<StoredReleaseFile>> findOfSoftware(UUID softwareId) {
        Map<UUID, List<StoredReleaseFile>> files = new HashMap<>();
        jdbc.sql("""
                        WITH RECURSIVE tree AS (
                            SELECT f.release_id, f.id, f.parent_id, f.file_name, f.directory, ARRAY[f.position] AS place
                            FROM release_file f
                            JOIN software_release r ON r.id = f.release_id
                            WHERE r.software_id = :software AND f.parent_id IS NULL
                            UNION ALL
                            SELECT f.release_id, f.id, f.parent_id, f.file_name, f.directory, tree.place || f.position
                            FROM release_file f
                            JOIN tree ON f.release_id = tree.release_id AND f.parent_id = tree.id
                        )
                        SELECT release_id, id, parent_id, file_name FROM tree WHERE NOT directory ORDER BY release_id, place
                        """).param("software", softwareId).query((RowCallbackHandler)
                rs -> files.computeIfAbsent(rs.getObject("release_id", UUID.class), unused -> new ArrayList<>())
                        .add(new StoredReleaseFile(
                                rs.getObject("id", UUID.class),
                                rs.getObject("parent_id", UUID.class),
                                rs.getString("file_name"))));
        return files;
    }

    private static ReleaseFileItem toItem(Row row, Map<UUID, List<Row>> children) {
        UUID id = Objects.requireNonNull(row.id);
        return new ReleaseFileItem(
                id,
                Objects.requireNonNull(row.name),
                row.size,
                row.directory,
                row.executable,
                row.unreadable,
                children.getOrDefault(id, List.of()).stream()
                        .map(child -> toItem(child, children))
                        .toList());
    }

    private record Row(
            boolean archive,
            @Nullable UUID id,
            @Nullable UUID parent,
            @Nullable String name,
            @Nullable Long size,
            boolean directory,
            boolean executable,
            boolean unreadable) {}
}
