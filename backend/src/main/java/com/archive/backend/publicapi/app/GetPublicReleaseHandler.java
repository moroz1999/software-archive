package com.archive.backend.publicapi.app;

import com.archive.backend.publicapi.read.PublicSoftwareReadRepository;
import com.archive.backend.publicapi.read.ReleaseEntry;
import com.archive.backend.software.domain.ReleaseNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetPublicReleaseHandler {

    private final PublicSoftwareReadRepository reads;

    @Transactional(readOnly = true)
    public ReleaseEntry handle(GetPublicReleaseQuery q) {
        return reads.findRelease(q.id().value()).orElseThrow(ReleaseNotFoundException::new);
    }
}
