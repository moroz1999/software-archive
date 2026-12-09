package com.archive.backend.publicapi.app;

import com.archive.backend.author.domain.AuthorNotFoundException;
import com.archive.backend.publicapi.read.PersonEntry;
import com.archive.backend.publicapi.read.PublicAuthorReadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetPublicPersonHandler {

    private final PublicAuthorReadRepository reads;

    @Transactional(readOnly = true)
    public PersonEntry handle(GetPublicPersonQuery q) {
        return reads.findPerson(q.id().value()).orElseThrow(AuthorNotFoundException::new);
    }
}
