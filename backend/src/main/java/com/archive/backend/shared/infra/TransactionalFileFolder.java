package com.archive.backend.shared.infra;

import com.archive.backend.shared.domain.file.FileContent;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * A folder of uploaded files, each named by its id, that follow the change keeping them: a file stored by a change that
 * rolls back is deleted at once, and a discarded one is deleted only once its change commits, so a failed deletion
 * keeps it. A file is written aside and moved in, so it is either whole or absent.
 */
public final class TransactionalFileFolder {

    private final Path root;

    public TransactionalFileFolder(Path root) {
        this.root = root;
    }

    /** Where the file of the id lies, or would lie. */
    public Path file(UUID id) {
        return root.resolve(id.toString());
    }

    /** Streams the content into the file of the id, never holding it whole in memory. */
    public void store(UUID id, FileContent content) {
        Path file = file(id);
        try {
            Files.createDirectories(root);
            Path part = Files.createTempFile(root, id.toString(), ".part");
            try (InputStream in = content.open()) {
                Files.copy(in, part, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                Files.deleteIfExists(part);
                throw e;
            }
            Files.move(part, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store the file " + file, e);
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        delete(file);
                    }
                }
            });
        }
    }

    /** Deletes the files of the ids once the change commits; at once outside a change. */
    public void discard(List<UUID> ids) {
        List<Path> discarded = ids.stream().map(this::file).toList();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    discarded.forEach(TransactionalFileFolder::delete);
                }
            });
        } else {
            discarded.forEach(TransactionalFileFolder::delete);
        }
    }

    private static void delete(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not delete the file " + file, e);
        }
    }
}
