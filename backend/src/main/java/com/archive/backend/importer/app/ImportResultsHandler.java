package com.archive.backend.importer.app;

import com.archive.backend.event.app.CreateCompoCommand;
import com.archive.backend.event.app.CreateCompoHandler;
import com.archive.backend.event.app.CreateEventCommand;
import com.archive.backend.event.app.CreateEventHandler;
import com.archive.backend.event.app.EnterWorkCommand;
import com.archive.backend.event.app.EnterWorkHandler;
import com.archive.backend.event.domain.EventDates;
import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.EventKind;
import com.archive.backend.event.domain.compo.CompoId;
import com.archive.backend.importer.domain.Importer;
import com.archive.backend.importer.domain.run.ImportLogEntry;
import com.archive.backend.importer.domain.source.MatchingEvents;
import com.archive.backend.importer.domain.source.SourceCompoEntry;
import com.archive.backend.importer.domain.source.SourceProgram;
import com.archive.backend.importer.domain.source.SourceWarning;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Enters a program in the compos the source names (docs/domain/imports.md#results), unless its software has results
 * already: the event and the compo are found by their titles or created, and a title the archive holds twice takes no
 * result. Tells what it created and what it could not take, as lines of the log.
 */
@Service
@RequiredArgsConstructor
public class ImportResultsHandler {

    private final MatchingEvents matching;
    private final CreateEventHandler createEvent;
    private final CreateCompoHandler createCompo;
    private final EnterWorkHandler enterWork;

    @Transactional
    public List<ImportLogEntry> handle(ImportResultsCommand c) {
        SourceProgram program = c.program();
        List<ImportLogEntry> lines = new ArrayList<>();
        if (program.compoEntries().isEmpty() || matching.hasResults(c.software())) {
            return lines;
        }
        for (SourceCompoEntry result : program.compoEntries()) {
            List<EventId> events = matching.events(result.event());
            if (events.size() > 1) {
                lines.add(warning(
                        program,
                        SourceWarning.Kind.EVENT_AMBIGUOUS,
                        result.event().value()));
                continue;
            }
            EventId event = events.isEmpty() ? createEvent(result, lines) : events.getFirst();
            List<CompoId> compos = matching.compos(event, result.compo());
            if (compos.size() > 1) {
                lines.add(warning(
                        program,
                        SourceWarning.Kind.COMPO_AMBIGUOUS,
                        result.compo().value()));
                continue;
            }
            CompoId compo = compos.isEmpty() ? createCompo(event, result, lines) : compos.getFirst();
            enterWork.handle(new EnterWorkCommand(Importer.ACTOR, event, compo, c.software(), result.place(), null));
        }
        return lines;
    }

    private EventId createEvent(SourceCompoEntry result, List<ImportLogEntry> lines) {
        EventId event = createEvent.handle(new CreateEventCommand(
                Importer.ACTOR,
                result.event(),
                EventKind.DEMOPARTY,
                null,
                new EventDates(null, null, result.year()),
                null,
                null,
                List.of()));
        lines.add(new ImportLogEntry.CreatedEvent(event.value(), result.event().value()));
        return event;
    }

    private CompoId createCompo(EventId event, SourceCompoEntry result, List<ImportLogEntry> lines) {
        CompoId compo = createCompo.handle(new CreateCompoCommand(Importer.ACTOR, event, result.compo(), null, null));
        lines.add(new ImportLogEntry.CreatedCompo(
                event.value(),
                compo.value(),
                result.compo().value(),
                result.event().value()));
        return compo;
    }

    private static ImportLogEntry warning(SourceProgram program, SourceWarning.Kind kind, String value) {
        return new ImportLogEntry.Warning(
                program.id(), program.page(), program.title().value(), new SourceWarning(kind, value));
    }
}
