package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.ddd.ValueObject;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The manuals of software, in their order (docs/domain/software.md#manuals). */
@ValueObject
public record Manuals(List<Manual> all) {

    public static final Manuals EMPTY = new Manuals(List.of());

    public Manuals {
        all = List.copyOf(all);
    }

    /** These with the added ones after them. */
    public Manuals plus(List<Manual> added) {
        return new Manuals(Stream.concat(all.stream(), added.stream()).toList());
    }

    /** These without the manual; fails when there is no such manual. */
    public Manuals without(ManualId id) {
        if (!ids().contains(id)) {
            throw new ManualNotFoundException();
        }
        return new Manuals(
                all.stream().filter(manual -> !manual.id().equals(id)).toList());
    }

    /** These in the order given, which has to name every one of them exactly once. */
    public Manuals reordered(List<ManualId> order) {
        Map<ManualId, Manual> byId = all.stream().collect(Collectors.toMap(Manual::id, Function.identity()));
        if (order.size() != all.size() || !new HashSet<>(order).equals(byId.keySet())) {
            throw new ManualOrderOutdatedException();
        }
        return new Manuals(order.stream().map(byId::get).toList());
    }

    public List<ManualId> ids() {
        return all.stream().map(Manual::id).toList();
    }
}
