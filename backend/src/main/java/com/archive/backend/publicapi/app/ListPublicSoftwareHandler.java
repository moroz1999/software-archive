package com.archive.backend.publicapi.app;

import com.archive.backend.hardware.domain.Platform;
import com.archive.backend.publicapi.read.PublicSoftwareReadRepository;
import com.archive.backend.publicapi.read.SoftwareItem;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListPublicSoftwareHandler {

    private final PublicSoftwareReadRepository reads;

    @Transactional(readOnly = true)
    public Page<SoftwareItem> handle(ListPublicSoftwareQuery q) {
        Platform platform = q.platform();
        return reads.findSoftware(
                platform == null ? null : platform.code(),
                q.modifiedSince(),
                q.page().number(),
                q.page().size());
    }
}
