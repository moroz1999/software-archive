package com.archive.backend.journal.web;

import com.archive.backend.journal.app.GetEntryHistoryHandler;
import com.archive.backend.journal.app.ListJournalHandler;
import com.archive.backend.journal.web.dto.HistoryLineDto;
import com.archive.backend.journal.web.dto.JournalEntryDto;
import com.archive.backend.journal.web.mapper.JournalWebMapper;
import com.archive.backend.shared.domain.Language;
import com.archive.backend.user.domain.Actor;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The journal of what users do to the entries of the archive (docs/features/journal.md). */
@RestController
@RequestMapping("/api/journal")
@RequiredArgsConstructor
public class JournalController {

    private final ListJournalHandler listHandler;
    private final GetEntryHistoryHandler historyHandler;
    private final JournalWebMapper webMapper;

    @GetMapping
    public Page<JournalEntryDto> list(
            Actor actor,
            @RequestParam(required = false) @Nullable String user,
            @RequestParam(required = false) @Parameter(schema = @Schema(ref = "JournalEntryType")) @Nullable
                    String type,
            Pageable pageable,
            Language language) {
        return listHandler
                .handle(webMapper.toListQuery(actor, user, type, pageable, language))
                .map(webMapper::toDto);
    }

    @GetMapping("/{type}/{id}")
    public List<HistoryLineDto> history(
            @PathVariable @Parameter(schema = @Schema(ref = "JournalEntryType")) String type, @PathVariable UUID id) {
        return webMapper.toDtos(historyHandler.handle(webMapper.toHistoryQuery(type, id)));
    }
}
