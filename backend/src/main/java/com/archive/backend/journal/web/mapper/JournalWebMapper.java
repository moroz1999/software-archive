package com.archive.backend.journal.web.mapper;

import com.archive.backend.journal.app.GetEntryHistoryQuery;
import com.archive.backend.journal.app.ListJournalQuery;
import com.archive.backend.journal.domain.EntryRef;
import com.archive.backend.journal.domain.EntryType;
import com.archive.backend.journal.read.HistoryLine;
import com.archive.backend.journal.read.JournalLine;
import com.archive.backend.journal.web.dto.HistoryLineDto;
import com.archive.backend.journal.web.dto.JournalEntryDto;
import com.archive.backend.shared.domain.Language;
import com.archive.backend.user.domain.Actor;
import com.archive.backend.user.domain.UserSearch;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.springframework.data.domain.Pageable;

@Mapper(componentModel = "spring")
public interface JournalWebMapper {

    default ListJournalQuery toListQuery(
            Actor actor, @Nullable String user, @Nullable String type, Pageable pageable, Language language) {
        return new ListJournalQuery(
                actor, UserSearch.of(user), type == null ? null : EntryType.fromCode(type), pageable, language);
    }

    default GetEntryHistoryQuery toHistoryQuery(String type, UUID id) {
        return new GetEntryHistoryQuery(new EntryRef(EntryType.fromCode(type), id));
    }

    JournalEntryDto toDto(JournalLine line);

    HistoryLineDto toDto(HistoryLine line);

    List<HistoryLineDto> toDtos(List<HistoryLine> lines);
}
