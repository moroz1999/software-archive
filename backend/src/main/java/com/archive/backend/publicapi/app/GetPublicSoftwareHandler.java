package com.archive.backend.publicapi.app;

import com.archive.backend.publicapi.read.PublicSoftwareReadRepository;
import com.archive.backend.publicapi.read.SoftwareEntry;
import com.archive.backend.software.domain.SoftwareNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetPublicSoftwareHandler {

    private final PublicSoftwareReadRepository reads;

    @Transactional(readOnly = true)
    public SoftwareEntry handle(GetPublicSoftwareQuery q) {
        return reads.findSoftware(q.id().value()).orElseThrow(SoftwareNotFoundException::new);
    }
}
