package com.archive.backend.publicapi.infra;

import static com.archive.backend.publicapi.infra.PublicSql.names;

import com.archive.backend.publicapi.read.CategoryEntry;
import com.archive.backend.publicapi.read.CategoryNode;
import com.archive.backend.publicapi.read.CategoryReference;
import com.archive.backend.publicapi.read.PublicCategoryReadRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JdbcPublicCategoryReadRepository implements PublicCategoryReadRepository {

    private static final String NAMES = names("category_title", "category_id", "title", "c.id");

    private final JdbcClient jdbc;

    @Override
    public List<CategoryNode> findTree() {
        List<Row> rows = jdbc.sql("""
                        SELECT c.id, c.parent_id, %s AS names FROM category c
                        ORDER BY c.parent_id NULLS FIRST, c.position, c.id
                        """.formatted(NAMES))
                .query((rs, row) -> new Row(
                        rs.getObject("id", UUID.class), rs.getObject("parent_id", UUID.class), names(rs, "names")))
                .list();
        Map<@Nullable UUID, List<Row>> children = new HashMap<>();
        rows.forEach(row -> children.computeIfAbsent(row.parent, unused -> new ArrayList<>())
                .add(row));
        return nodes(null, children);
    }

    private static List<CategoryNode> nodes(@Nullable UUID parent, Map<@Nullable UUID, List<Row>> children) {
        return children.getOrDefault(parent, List.of()).stream()
                .map(row -> new CategoryNode(row.id, row.names, nodes(row.id, children)))
                .toList();
    }

    @Override
    public Optional<CategoryEntry> findCategory(UUID id) {
        return jdbc.sql("SELECT c.id, c.parent_id, %s AS names, c.modified_at FROM category c WHERE c.id = :id"
                        .formatted(NAMES))
                .param("id", id)
                .query((rs, row) -> new CategoryEntry(
                        id,
                        names(rs, "names"),
                        rs.getObject("parent_id", UUID.class),
                        jdbc.sql("""
                                        SELECT c.id, %s AS names FROM category c
                                        WHERE c.parent_id = :id ORDER BY c.position, c.id
                                        """.formatted(NAMES))
                                .param("id", id)
                                .query((child, n) ->
                                        new CategoryReference(child.getObject("id", UUID.class), names(child, "names")))
                                .list(),
                        PublicSql.instant(rs, "modified_at")))
                .optional();
    }

    private record Row(UUID id, @Nullable UUID parent, Map<String, String> names) {}
}
