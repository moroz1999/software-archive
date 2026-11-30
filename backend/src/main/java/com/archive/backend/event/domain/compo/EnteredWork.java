package com.archive.backend.event.domain.compo;

import com.archive.backend.shared.domain.ddd.ValueObject;
import com.archive.backend.software.domain.SoftwareId;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A work of the archive entered in a compo. Only {@link EnteredWorks} builds one, checking the work is in the archive;
 * storage restores what was checked.
 */
@ValueObject
public final class EnteredWork {

    private final SoftwareId software;

    EnteredWork(SoftwareId software) {
        this.software = Objects.requireNonNull(software, "software");
    }

    /** A work read back from storage: it was checked when stored. */
    public static EnteredWork restore(SoftwareId software) {
        return new EnteredWork(software);
    }

    public SoftwareId software() {
        return software;
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof EnteredWork work && work.software.equals(software);
    }

    @Override
    public int hashCode() {
        return software.hashCode();
    }

    @Override
    public String toString() {
        return "EnteredWork[" + software + "]";
    }
}
