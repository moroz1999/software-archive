package com.archive.backend.publicapi.app;

import com.archive.backend.hardware.domain.Platform;
import com.archive.backend.publicapi.read.PublicSoftwareReadRepository;
import com.archive.backend.publicapi.read.ReleaseItem;
import com.archive.backend.software.domain.SoftwareId;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListPublicReleasesHandler {

    private final PublicSoftwareReadRepository reads;

    @Transactional(readOnly = true)
    public Page<ReleaseItem> handle(ListPublicReleasesQuery q) {
        SoftwareId software = q.software();
        Platform platform = q.platform();
        return reads.findReleases(
                software == null ? null : software.value(),
                platform == null ? null : platform.code(),
                q.modifiedSince(),
                q.page().number(),
                q.page().size());
    }
}
