package com.archive.backend.software.infra;

import com.archive.backend.hardware.domain.Platform;
import com.archive.backend.shared.infra.TransactionalFileFolder;
import com.archive.backend.software.domain.ReleaseArchiveForParsing;
import com.archive.backend.software.domain.ReleaseArchiveId;
import com.archive.backend.software.domain.ReleaseArchiveRepository;
import com.archive.backend.software.domain.ReleaseArchiveUpload;
import com.archive.backend.software.domain.ReleaseArchivesForParsing;
import com.archive.backend.software.domain.ReleaseId;
import com.archive.backend.software.read.ReleaseArchiveFile;
import com.archive.backend.software.read.ReleaseArchiveFileSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Release archives stored under internal UUIDs, following their database transactions. */
@Repository
public class FileSystemReleaseArchives
        implements ReleaseArchiveRepository, ReleaseArchiveFileSource, ReleaseArchivesForParsing {

    private final TransactionalFileFolder folder;
    private final JdbcClient jdbc;

    public FileSystemReleaseArchives(ReleaseArchiveStorageProperties properties, JdbcClient jdbc) {
        this.folder = new TransactionalFileFolder(properties.folder());
        this.jdbc = jdbc;
    }

    @Override
    public void store(ReleaseArchiveId id, ReleaseArchiveUpload upload) {
        folder.store(id.value(), upload.content());
    }

    @Override
    public void discard(List<ReleaseArchiveId> ids) {
        folder.discard(ids.stream().map(ReleaseArchiveId::value).toList());
    }

    @Override
    public Optional<ReleaseArchiveFile> find(UUID softwareId, UUID releaseId) {
        return jdbc.sql("""
                        SELECT archive_id, archive_file_name, archive_size
                        FROM software_release
                        WHERE software_id = :softwareId AND id = :releaseId AND archive_id IS NOT NULL
                        """)
                .param("softwareId", softwareId)
                .param("releaseId", releaseId)
                .query((rs, row) -> new ReleaseArchiveFile(
                        file(rs.getObject("archive_id", UUID.class)),
                        rs.getString("archive_file_name"),
                        rs.getLong("archive_size")))
                .optional()
                .filter(found -> Files.isRegularFile(found.path()));
    }

    @Override
    public List<ReleaseId> findAllIds() {
        return jdbc.sql("SELECT id FROM software_release WHERE archive_id IS NOT NULL ORDER BY id")
                .query((rs, row) -> new ReleaseId(rs.getObject("id", UUID.class)))
                .list();
    }

    @Override
    public Optional<ReleaseArchiveForParsing> find(ReleaseId release) {
        return jdbc.sql("""
                        SELECT s.platform_code, r.archive_id, r.archive_file_name, r.archive_size
                        FROM software_release r
                        JOIN software s ON s.id = r.software_id
                        WHERE r.id = :release AND r.archive_id IS NOT NULL
                        """)
                .param("release", release.value())
                .query((rs, row) -> {
                    Path path = file(rs.getObject("archive_id", UUID.class));
                    return new ReleaseArchiveForParsing(
                            Platform.fromCode(rs.getString("platform_code")),
                            new ReleaseArchiveUpload(
                                    rs.getString("archive_file_name"),
                                    rs.getLong("archive_size"),
                                    () -> Files.newInputStream(path)));
                })
                .optional();
    }

    private Path file(UUID id) {
        return folder.file(id);
    }
}
