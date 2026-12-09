package com.archive.backend.publicapi.app;

import com.archive.backend.label.domain.LabelNotFoundException;
import com.archive.backend.publicapi.read.LabelEntry;
import com.archive.backend.publicapi.read.PublicAuthorReadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetPublicLabelHandler {

    private final PublicAuthorReadRepository reads;

    @Transactional(readOnly = true)
    public LabelEntry handle(GetPublicLabelQuery q) {
        return reads.findLabel(q.id().value()).orElseThrow(LabelNotFoundException::new);
    }
}
