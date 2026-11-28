package com.archive.backend.hardware.infra;

import com.archive.backend.hardware.read.HardwareDetails;
import com.archive.backend.hardware.read.HardwareGroupDetails;
import com.archive.backend.hardware.read.HardwareGroupItem;
import com.archive.backend.hardware.read.HardwareItem;
import com.archive.backend.hardware.read.HardwareNameSql;
import com.archive.backend.hardware.read.HardwareReadRepository;
import com.archive.backend.hardware.read.PlatformItem;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JdbcHardwareReadRepository implements HardwareReadRepository {

    /** The hardware {@code hw} where {@code %s} holds, named, with its group named, in the order it is shown. */
    private static final String ITEMS =
            """
            SELECT h.code, h.name, h.hardware_group, h.group_name
            FROM (SELECT hw.code, %s AS name, hw.hardware_group, %s AS group_name, g.position
                  FROM hardware hw
                  JOIN hardware_group g ON g.code = hw.hardware_group
                  WHERE %%s) h
            ORDER BY h.position, lower(h.name), h.code
            """.formatted(HardwareNameSql.hardware("hw.code"), HardwareNameSql.group("g.code"));

    private final JdbcClient jdbc;

    @Override
    public List<HardwareItem> findByPlatform(String platform, String language) {
        return jdbc.sql(ITEMS.formatted(
                        "hw.code IN (SELECT hardware_code FROM hardware_platform WHERE platform_code = :platform)"))
                .param("platform", platform)
                .param("language", language)
                .query((rs, row) -> new HardwareItem(
                        rs.getString("code"),
                        rs.getString("name"),
                        rs.getString("hardware_group"),
                        rs.getString("group_name")))
                .list();
    }

    @Override
    public List<HardwareItem> findByCodes(Collection<String> codes, String language) {
        if (codes.isEmpty()) {
            return List.of();
        }
        return jdbc.sql(ITEMS.formatted("hw.code IN (:codes)"))
                .param("codes", List.copyOf(codes))
                .param("language", language)
                .query((rs, row) -> new HardwareItem(
                        rs.getString("code"),
                        rs.getString("name"),
                        rs.getString("hardware_group"),
                        rs.getString("group_name")))
                .list();
    }

    @Override
    public List<HardwareGroupItem> findGroups(String language) {
        return jdbc.sql("""
                        WITH named_hardware AS (
                            SELECT hw.code, hw.hardware_group, %s AS name FROM hardware hw
                        )
                        SELECT g.code AS group_code, %s AS group_name, h.code, h.name,
                               ARRAY(SELECT l.code FROM language l
                                     WHERE NOT EXISTS (SELECT 1 FROM hardware_name n
                                                       WHERE n.hardware_code = h.code AND n.language = l.code)
                                     ORDER BY l.code) AS missing_languages,
                               COALESCE(p.codes, ARRAY[]::text[]) AS platform_codes,
                               COALESCE(p.names, ARRAY[]::text[]) AS platform_names
                        FROM hardware_group g
                        LEFT JOIN named_hardware h ON h.hardware_group = g.code
                        LEFT JOIN LATERAL (
                            SELECT array_agg(hp.platform_code ORDER BY hp.platform_code) AS codes,
                                   array_agg(%s ORDER BY hp.platform_code) AS names
                            FROM hardware_platform hp WHERE hp.hardware_code = h.code
                        ) p ON true
                        ORDER BY g.position, lower(h.name), h.code
                        """.formatted(
                                HardwareNameSql.hardware("hw.code"),
                                HardwareNameSql.group("g.code"),
                                HardwareNameSql.platform("hp.platform_code")))
                .param("language", language)
                .query(rs -> {
                    record Group(String code, String name) {}

                    Map<Group, List<HardwareGroupItem.Entry>> groups = new LinkedHashMap<>();
                    while (rs.next()) {
                        Group group = new Group(rs.getString("group_code"), rs.getString("group_name"));
                        List<HardwareGroupItem.Entry> hardware =
                                groups.computeIfAbsent(group, key -> new ArrayList<>());
                        String code = rs.getString("code");
                        if (code != null) {
                            String[] platformCodes =
                                    (String[]) rs.getArray("platform_codes").getArray();
                            String[] platformNames =
                                    (String[]) rs.getArray("platform_names").getArray();
                            List<PlatformItem> platforms = new ArrayList<>(platformCodes.length);
                            for (int i = 0; i < platformCodes.length; i++) {
                                platforms.add(new PlatformItem(platformCodes[i], platformNames[i]));
                            }
                            List<String> missingLanguages = List.of(
                                    (String[]) rs.getArray("missing_languages").getArray());
                            hardware.add(new HardwareGroupItem.Entry(
                                    code, rs.getString("name"), platforms, missingLanguages));
                        }
                    }
                    return groups.entrySet().stream()
                            .map(group -> new HardwareGroupItem(
                                    group.getKey().code(), group.getKey().name(), group.getValue()))
                            .toList();
                });
    }

    @Override
    public Optional<HardwareGroupDetails> findGroup(String code) {
        return jdbc.sql("SELECT code FROM hardware_group WHERE code = :code")
                .param("code", code)
                .query(String.class)
                .optional()
                .map(found -> new HardwareGroupDetails(found, names("hardware_group_name", "group_code", found)));
    }

    @Override
    public Optional<HardwareDetails> findHardware(String code) {
        return jdbc.sql("SELECT code, hardware_group FROM hardware WHERE code = :code")
                .param("code", code)
                .query((rs, row) -> new HardwareDetails(
                        rs.getString("code"),
                        names("hardware_name", "hardware_code", code),
                        rs.getString("hardware_group"),
                        jdbc.sql("SELECT platform_code FROM hardware_platform WHERE hardware_code = :code"
                                        + " ORDER BY platform_code")
                                .param("code", code)
                                .query(String.class)
                                .list()))
                .optional();
    }

    private Map<String, String> names(String table, String ownerColumn, String owner) {
        Map<String, String> names = new HashMap<>();
        jdbc.sql("SELECT language, name FROM " + table + " WHERE " + ownerColumn + " = :code")
                .param("code", owner)
                .query((rs, row) -> names.put(rs.getString("language"), rs.getString("name")))
                .list();
        return names;
    }
}
