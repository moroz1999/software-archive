package com.archive.backend.publicapi.infra;

import com.archive.backend.publicapi.read.Location;
import com.archive.backend.shared.read.ExternalOrigin;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * What the read repositories of the public API share: names in every language, pages in the order of ids, locations and
 * import origins.
 */
final class PublicSql {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final TypeReference<TreeMap<String, String>> NAMES = new TypeReference<>() {};

    private PublicSql() {}

    /**
     * SQL of the names of {@code owner} (an SQL expression such as {@code s.platform_code}) in every language, as a JSON
     * object by the codes of the languages; {@link #names} reads it.
     */
    static String names(String table, String ownerColumn, String nameColumn, String owner) {
        return "(SELECT jsonb_object_agg(n.language, n.%3$s) FROM %1$s n WHERE n.%2$s = %4$s)::text"
                .formatted(table, ownerColumn, nameColumn, owner);
    }

    /** The names read from a column of {@link #names}, by the codes of their languages; none for no names. */
    static Map<String, String> names(ResultSet rs, String column) throws SQLException {
        String json = rs.getString(column);
        if (json == null) {
            return Map.of();
        }
        try {
            return JSON.readValue(json, NAMES);
        } catch (JsonProcessingException e) {
            throw new SQLException("Names are no JSON object: " + json, e);
        }
    }

    /**
     * The rows of {@code from} changed at {@code since} or later, by its column {@code column}: a WHERE clause, its
     * parameter put to {@code params}; nothing without a moment.
     */
    static String changedSince(String from, String column, @Nullable Instant since, Map<String, Object> params) {
        if (since == null) {
            return from;
        }
        params.put("since", Timestamp.from(since));
        return from + " WHERE " + column + " >= :since";
    }

    static Instant instant(ResultSet rs, String column) throws SQLException {
        return Objects.requireNonNull(rs.getTimestamp(column)).toInstant();
    }

    static List<String> texts(ResultSet rs, String column) throws SQLException {
        Array array = rs.getArray(column);
        return array == null ? List.of() : Arrays.asList((String[]) array.getArray());
    }

    /**
     * A page of rows {@code SELECT columns FROM from} in the order of {@code order}, its parameters bound to every
     * query, so a reader walking the pages meets every row once.
     */
    static <T> Page<T> page(
            JdbcClient jdbc,
            String columns,
            String from,
            String order,
            Map<String, ?> params,
            int number,
            int size,
            RowMapper<T> rows) {
        long total = jdbc.sql("SELECT count(*) FROM " + from)
                .params(params)
                .query(Long.class)
                .single();
        List<T> content = jdbc.sql(
                        "SELECT " + columns + " FROM " + from + " ORDER BY " + order + " LIMIT :limit OFFSET :offset")
                .params(params)
                .param("limit", size)
                .param("offset", (long) number * size)
                .query(rows)
                .list();
        return new PageImpl<>(content, PageRequest.of(number, size), total);
    }

    /** The places of an owner of the type stored in {@code entity_location}, the primary one first. */
    static List<Location> locations(JdbcClient jdbc, String entityType, UUID owner) {
        return jdbc.sql("""
                        SELECT country_id, code, country, city_id, city,
                               ROW_NUMBER() OVER (ORDER BY marked DESC, located_id) = 1 AS is_primary
                        FROM (SELECT l.id AS located_id, co.id AS country_id, co.code, %s AS country,
                                     ci.id AS city_id, %s AS city, COALESCE(l.is_primary, FALSE) AS marked
                              FROM entity_location l
                              LEFT JOIN city ci ON ci.id = l.city_id
                              LEFT JOIN country co ON co.id = COALESCE(l.country_id, ci.country_id)
                              WHERE l.entity_type = :type AND l.entity_id = :owner) located
                        ORDER BY marked DESC, located_id
                        """.formatted(
                                names("country_name", "country_id", "name", "co.id"),
                                names("city_name", "city_id", "name", "ci.id")))
                .param("type", entityType)
                .param("owner", owner)
                .query((rs, row) -> {
                    UUID country = rs.getObject("country_id", UUID.class);
                    UUID city = rs.getObject("city_id", UUID.class);
                    return new Location(
                            country == null ? null : new Location.Country(country, code(rs), names(rs, "country")),
                            city == null ? null : new Location.City(city, names(rs, "city")),
                            rs.getBoolean("is_primary"));
                })
                .list();
    }

    private static @Nullable String code(ResultSet rs) throws SQLException {
        String code = rs.getString("code");
        return code == null ? null : code.strip();
    }

    /** Where imports took an entry of the kind stored in {@code external_origin} from. */
    static List<ExternalOrigin> origins(JdbcClient jdbc, String kind, UUID entity) {
        return jdbc.sql("""
                        SELECT origin, external_id, url FROM external_origin
                        WHERE kind = :kind AND entity_id = :entity
                        ORDER BY origin, external_id
                        """)
                .param("kind", kind)
                .param("entity", entity)
                .query((rs, row) ->
                        new ExternalOrigin(rs.getString("origin"), rs.getString("external_id"), rs.getString("url")))
                .list();
    }
}
