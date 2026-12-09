package com.archive.backend.publicapi.read;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;

/** People, groups and labels for the public API, in the order of their ids. */
public interface PublicAuthorReadRepository {

    Page<ListedAuthor> findPeople(int page, int size);

    Optional<PersonEntry> findPerson(UUID id);

    Page<ListedAuthor> findGroups(int page, int size);

    Optional<GroupEntry> findGroup(UUID id);

    Page<ListedAuthor> findLabels(int page, int size);

    Optional<LabelEntry> findLabel(UUID id);
}
