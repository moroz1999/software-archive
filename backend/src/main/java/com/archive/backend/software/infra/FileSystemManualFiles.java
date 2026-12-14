package com.archive.backend.software.infra;

import com.archive.backend.shared.infra.TransactionalFileFolder;
import com.archive.backend.software.domain.ManualFileRepository;
import com.archive.backend.software.domain.ManualId;
import com.archive.backend.software.domain.ManualUpload;
import com.archive.backend.software.read.ManualFile;
import com.archive.backend.software.read.ManualFileSource;
import java.nio.file.Files;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * The files of manuals in their storage folder, each named by its manual. The files follow the change that keeps the
 * manuals (docs/features/manuals.md#storage).
 */
@Repository
public class FileSystemManualFiles implements ManualFileRepository, ManualFileSource {

    private final TransactionalFileFolder folder;
    private final JdbcClient jdbc;

    public FileSystemManualFiles(ManualStorageProperties properties, JdbcClient jdbc) {
        this.folder = new TransactionalFileFolder(properties.folder());
        this.jdbc = jdbc;
    }

    @Override
    public void store(ManualId id, ManualUpload upload) {
        folder.store(id.value(), upload.content());
    }

    @Override
    public void discard(List<ManualId> ids) {
        folder.discard(ids.stream().map(ManualId::value).toList());
    }

    @Override
    public Optional<ManualFile> find(UUID manualId) {
        return jdbc.sql("SELECT file_name, format FROM software_manual WHERE id = :id")
                .param("id", manualId)
                .query((rs, row) ->
                        new ManualFile(folder.file(manualId), rs.getString("file_name"), rs.getString("format")))
                .optional()
                .filter(found -> Files.isRegularFile(found.path()));
    }
}
