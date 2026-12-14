package com.archive.backend.software.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.archive.backend.IntegrationTest;
import com.archive.backend.software.domain.ManualId;
import com.archive.backend.software.domain.TestManuals;
import com.archive.backend.software.read.ManualFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/** The files of manuals follow the change that keeps them (docs/features/manuals.md#storage). */
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@IntegrationTest
class FileSystemManualFilesIT {

    private static final UUID ELITE = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Autowired
    private FileSystemManualFiles files;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactions;

    private ManualId manual;

    @BeforeEach
    void elite() {
        jdbc.update("DELETE FROM software");
        jdbc.update("INSERT INTO software (id, title, platform_code) VALUES (?, 'Elite', 'vector')", ELITE);
        manual = new ManualId(UUID.randomUUID());
    }

    @Test
    void storesAndFindsTheManualByteForByteUnderItsOriginalName() throws IOException {
        inTransaction(() -> {
            keep(manual);
            files.store(manual, TestManuals.upload(TestManuals.pdf(), "Elite.pdf"));
        });

        ManualFile file = files.find(manual.value()).orElseThrow();
        assertThat(file.fileName()).isEqualTo("Elite.pdf");
        assertThat(file.format()).isEqualTo("pdf");
        assertThat(Files.readAllBytes(file.path())).isEqualTo(TestManuals.pdf());
    }

    @Test
    void deletesAStoredManualWhenItsChangeRollsBack() {
        Path[] stored = new Path[1];
        rolledBack(() -> {
            keep(manual);
            files.store(manual, TestManuals.upload(TestManuals.pdf(), "Elite.pdf"));
            stored[0] = files.find(manual.value()).orElseThrow().path();
            assertThat(stored[0]).exists();
        });

        assertThat(stored[0]).doesNotExist();
    }

    @Test
    void deletesADiscardedManualOnlyAfterCommit() {
        inTransaction(() -> {
            keep(manual);
            files.store(manual, TestManuals.upload(TestManuals.pdf(), "Elite.pdf"));
        });
        Path stored = files.find(manual.value()).orElseThrow().path();

        rolledBack(() -> files.discard(List.of(manual)));
        assertThat(stored).exists();

        inTransaction(() -> files.discard(List.of(manual)));
        assertThat(stored).doesNotExist();
    }

    private void keep(ManualId id) {
        jdbc.update("""
                INSERT INTO software_manual (software_id, position, id, format, file_name, size)
                VALUES (?, 0, ?, 'pdf', 'Elite.pdf', ?)""", ELITE, id.value(), TestManuals.pdf().length);
    }

    private void inTransaction(Runnable work) {
        new TransactionTemplate(transactions).executeWithoutResult(status -> work.run());
    }

    private void rolledBack(Runnable work) {
        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            work.run();
            status.setRollbackOnly();
        });
    }
}
