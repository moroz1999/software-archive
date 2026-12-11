package com.archive.backend.publicapi.read;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;

/** Software and releases for the public API, in the order of their ids, so that a reader can walk them all. */
public interface PublicSoftwareReadRepository {

    Page<SoftwareItem> findSoftware(@Nullable String platform, @Nullable Instant since, int page, int size);

    Optional<SoftwareEntry> findSoftware(UUID id);

    Page<ReleaseItem> findReleases(
            @Nullable UUID software, @Nullable String platform, @Nullable Instant since, int page, int size);

    Optional<ReleaseEntry> findRelease(UUID id);
}
