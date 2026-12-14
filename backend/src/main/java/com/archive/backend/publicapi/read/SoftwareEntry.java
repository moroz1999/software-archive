package com.archive.backend.publicapi.read;

import com.archive.backend.shared.read.ExternalOrigin;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Everything the archive knows about software, without the users around it. */
public record SoftwareEntry(
        UUID id,
        String title,
        List<AlternativeTitle> alternativeTitles,
        List<String> languages,
        @Nullable String description,
        @Nullable String instructions,
        @Nullable String releaseDate,
        String preservation,
        NamedCode platform,
        List<NamedCode> hardware,
        List<CategoryReference> categories,
        List<Credit> credits,
        List<Link> links,
        List<SoftwareReference> compilationItems,
        List<SoftwareReference> compilations,
        Lineage lineage,
        List<ExternalOrigin> origins,
        List<Picture> pictures,
        List<Manual> manuals,
        List<ReleaseItem> releases,
        Instant addedAt,
        Instant modifiedAt) {

    public record AlternativeTitle(String title, @Nullable String language) {}

    public record Link(String url, String type) {}

    public record Lineage(
            @Nullable String kind,
            @Nullable String reliability,
            List<String> rework,
            @Nullable String source) {}
}
