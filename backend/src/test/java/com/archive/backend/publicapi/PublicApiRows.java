package com.archive.backend.publicapi;

import com.archive.backend.user.TestActors;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.JdbcTemplate;

/** Entries of the archive put straight into the database for the tests of the public API, added by a user. */
public final class PublicApiRows {

    /** The moment every entry here was added at. */
    public static final Instant ADDED_AT = Instant.parse("2020-01-02T03:04:05Z");

    /** The name of the user who added them, which the public API never tells. */
    public static final String ADDED_BY_NAME = "TestAdmin";

    /** The category of games of the tree the migrations bring. */
    public static final UUID GAMES = UUID.fromString("081bf3a1-782b-5a8b-8d12-3b155e0a58cb");

    private PublicApiRows() {}

    public static UUID id(String block, int n) {
        return UUID.fromString("00000000-0000-0000-%s-%012d".formatted(block, n));
    }

    public static void software(JdbcTemplate jdbc, UUID id, String title, String platform) {
        jdbc.update(
                "INSERT INTO software (id, title, platform_code, added_by, created_at) VALUES (?, ?, ?, ?, ?)",
                id,
                title,
                platform,
                TestActors.ADMIN_ID.value(),
                Timestamp.from(ADDED_AT));
    }

    public static void release(JdbcTemplate jdbc, UUID id, UUID software, @Nullable String title, String type) {
        jdbc.update("""
                INSERT INTO software_release (id, software_id, title, type, added_by, created_at)
                VALUES (?, ?, ?, ?, ?, ?)""", id, software, title, type, TestActors.ADMIN_ID.value(), Timestamp.from(ADDED_AT));
    }

    public static void person(JdbcTemplate jdbc, UUID id, @Nullable String realName) {
        jdbc.update(
                "INSERT INTO person (id, real_name, added_by, created_at) VALUES (?, ?, ?, ?)",
                id,
                realName,
                TestActors.ADMIN_ID.value(),
                Timestamp.from(ADDED_AT));
    }

    public static void group(JdbcTemplate jdbc, UUID id, String name) {
        jdbc.update(
                "INSERT INTO \"group\" (id, name, added_by, created_at) VALUES (?, ?, ?, ?)",
                id,
                name,
                TestActors.ADMIN_ID.value(),
                Timestamp.from(ADDED_AT));
    }

    public static void label(
            JdbcTemplate jdbc, UUID id, String name, @Nullable UUID person, @Nullable UUID group, boolean displayName) {
        jdbc.update("""
                INSERT INTO label (id, name, person_id, group_id, is_display_name, added_by, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)""", id, name, person, group, displayName, TestActors.ADMIN_ID.value(), Timestamp.from(ADDED_AT));
    }

    public static void origin(JdbcTemplate jdbc, String kind, UUID entity, String externalId) {
        jdbc.update(
                "INSERT INTO external_origin (origin, kind, external_id, entity_id, url) VALUES ('zx.example', ?, ?, ?, ?)",
                kind,
                externalId,
                entity,
                "https://zx.example/" + externalId);
    }

    public static void location(
            JdbcTemplate jdbc, String type, UUID entity, @Nullable UUID country, @Nullable UUID city) {
        jdbc.update(
                "INSERT INTO entity_location (entity_type, entity_id, country_id, city_id, is_primary) VALUES (?, ?, ?, ?, true)",
                type,
                entity,
                country,
                city);
    }

    /** A vote, a rating and a comment of the user on software: what the public API never tells. */
    public static void userActivity(JdbcTemplate jdbc, UUID software) {
        jdbc.update(
                "INSERT INTO software_vote (software_id, user_id, value, cast_at) VALUES (?, ?, 5, now())",
                software,
                TestActors.ADMIN_ID.value());
        jdbc.update("INSERT INTO software_rating (software_id, rating, votes_amount) VALUES (?, 5, 1)", software);
        jdbc.update(
                "INSERT INTO comment (id, software_id, author_id, text, posted_at) VALUES (?, ?, ?, 'Great game', now())",
                UUID.randomUUID(),
                software,
                TestActors.ADMIN_ID.value());
    }
}
