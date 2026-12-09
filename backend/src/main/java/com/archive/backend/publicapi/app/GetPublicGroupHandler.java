package com.archive.backend.publicapi.app;

import com.archive.backend.group.domain.GroupNotFoundException;
import com.archive.backend.publicapi.read.GroupEntry;
import com.archive.backend.publicapi.read.PublicAuthorReadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetPublicGroupHandler {

    private final PublicAuthorReadRepository reads;

    @Transactional(readOnly = true)
    public GroupEntry handle(GetPublicGroupQuery q) {
        return reads.findGroup(q.id().value()).orElseThrow(GroupNotFoundException::new);
    }
}
