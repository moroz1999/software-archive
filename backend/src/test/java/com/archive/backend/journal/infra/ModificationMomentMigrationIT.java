package com.archive.backend.journal.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.archive.backend.IntegrationTest;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Entries of the archive kept before it remembered when they were changed count as changed when they were added;
 * those that do not remember even that count as changed when the archive began to remember (docs/domain/journal.md).
 */
@IntegrationTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class ModificationMomentMigrationIT {

    private static final String SCHEMA = "modification_moment_migration";
    private static final Instant ADDED = Instant.parse("2020-01-02T03:04:05Z");
    private static final UUID SOFTWARE = id(1);
    private static final UUID RELEASE = id(2);
    private static final UUID PERSON = id(3);
    private static final UUID GROUP = id(4);
    private static final UUID LABEL = id(5);
    private static final UUID EVENT = id(6);
    private static final UUID UNDATED_EVENT = id(7);

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbc;

    private static UUID id(int n) {
        return UUID.fromString("00000000-0000-0000-0e01-%012d".formatted(n));
    }

    @AfterEach
    void dropTheSchema() {
        jdbc.execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
    }

    @Test
    void takesTheMomentAnEntryWasAddedAndTheMomentOfTheMigrationWhereNoneIsKnown() {
        flyway(MigrationVersion.fromVersion("48")).migrate();
        Timestamp added = Timestamp.from(ADDED);
        insert(
                "INSERT INTO %s.software (id, title, platform_code, created_at) VALUES (?, 'Elite', 'vector', ?)",
                SOFTWARE, added);
        insert(
                "INSERT INTO %s.software_release (id, software_id, type, created_at) VALUES (?, ?, 'original', ?)",
                RELEASE, SOFTWARE, added);
        insert("INSERT INTO %s.person (id, real_name, created_at) VALUES (?, 'Ian Bell', ?)", PERSON, added);
        insert("INSERT INTO %s.\"group\" (id, name, created_at) VALUES (?, 'Crew', ?)", GROUP, added);
        insert(
                "INSERT INTO %s.label (id, name, is_display_name, created_at) VALUES (?, 'Ghost', false, ?)",
                LABEL, added);
        insert(
                "INSERT INTO %s.event (id, name, type, year, created_at) VALUES (?, 'Assembly', 'demoparty', 2024, ?)",
                EVENT, added);
        insert(
                "INSERT INTO %s.event (id, name, type, year, created_at) VALUES (?, 'Contest', 'competition', 1999, NULL)",
                UNDATED_EVENT);
        Instant before = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        flyway(MigrationVersion.LATEST).migrate();

        Instant after = Instant.now().plusSeconds(1);
        for (String table : List.of("software", "software_release", "person", "\"group\"", "label")) {
            assertThat(modifiedAt(table)).as(table).containsExactly(ADDED);
        }
        assertThat(modifiedAt("event", EVENT)).isEqualTo(ADDED);
        assertThat(modifiedAt("event", UNDATED_EVENT)).isBetween(before, after);
        assertThat(modifiedAt("category"))
                .isNotEmpty()
                .allSatisfy(at -> assertThat(at).isBetween(before, after));
    }

    private void insert(String sql, Object... args) {
        jdbc.update(sql.formatted(SCHEMA), args);
    }

    private List<Instant> modifiedAt(String table) {
        return jdbc.queryForList("SELECT modified_at FROM %s.%s".formatted(SCHEMA, table), Timestamp.class).stream()
                .map(Timestamp::toInstant)
                .toList();
    }

    private Instant modifiedAt(String table, UUID id) {
        Timestamp at = jdbc.queryForObject(
                "SELECT modified_at FROM %s.%s WHERE id = ?".formatted(SCHEMA, table), Timestamp.class, id);
        assertThat(at).isNotNull();
        return at.toInstant();
    }

    private Flyway flyway(MigrationVersion target) {
        return Flyway.configure()
                .dataSource(dataSource)
                .schemas(SCHEMA)
                .locations("classpath:db/migration")
                .target(target)
                .load();
    }
}
