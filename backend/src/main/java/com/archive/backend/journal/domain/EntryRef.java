package com.archive.backend.journal.domain;

import com.archive.backend.author.domain.AuthorId;
import com.archive.backend.category.domain.CategoryId;
import com.archive.backend.event.domain.EventId;
import com.archive.backend.group.domain.GroupId;
import com.archive.backend.label.domain.LabelId;
import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.software.domain.ReleaseId;
import com.archive.backend.software.domain.SoftwareId;
import java.util.Objects;
import java.util.UUID;

/** An entry an action was done to or went to: its kind and its id, which stays after the entry is deleted. */
@ValueObject
public record EntryRef(EntryType type, UUID id) {

    public EntryRef {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(id, "id");
    }

    public static EntryRef of(SoftwareId id) {
        return new EntryRef(EntryType.SOFTWARE, id.value());
    }

    public static EntryRef of(ReleaseId id) {
        return new EntryRef(EntryType.RELEASE, id.value());
    }

    public static EntryRef of(AuthorId id) {
        return new EntryRef(EntryType.PERSON, id.value());
    }

    public static EntryRef of(GroupId id) {
        return new EntryRef(EntryType.GROUP, id.value());
    }

    public static EntryRef of(LabelId id) {
        return new EntryRef(EntryType.LABEL, id.value());
    }

    public static EntryRef of(CategoryId id) {
        return new EntryRef(EntryType.CATEGORY, id.value());
    }

    public static EntryRef of(EventId id) {
        return new EntryRef(EntryType.EVENT, id.value());
    }
}
