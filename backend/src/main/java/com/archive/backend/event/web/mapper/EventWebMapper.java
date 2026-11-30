package com.archive.backend.event.web.mapper;

import com.archive.backend.event.app.CorrectEntryCommand;
import com.archive.backend.event.app.CreateCompoCommand;
import com.archive.backend.event.app.CreateEventCommand;
import com.archive.backend.event.app.EnterWorkCommand;
import com.archive.backend.event.app.ListEventsQuery;
import com.archive.backend.event.app.UpdateCompoCommand;
import com.archive.backend.event.app.UpdateEventCommand;
import com.archive.backend.event.domain.EventDates;
import com.archive.backend.event.domain.EventDescription;
import com.archive.backend.event.domain.EventFormat;
import com.archive.backend.event.domain.EventId;
import com.archive.backend.event.domain.EventKind;
import com.archive.backend.event.domain.EventOrder;
import com.archive.backend.event.domain.EventTitle;
import com.archive.backend.event.domain.EventWebsite;
import com.archive.backend.event.domain.compo.CompoEntryId;
import com.archive.backend.event.domain.compo.CompoId;
import com.archive.backend.event.domain.compo.CompoTitle;
import com.archive.backend.event.domain.compo.CompoType;
import com.archive.backend.event.domain.compo.EntryNotes;
import com.archive.backend.event.domain.compo.Placement;
import com.archive.backend.event.domain.compo.ResultsUrl;
import com.archive.backend.event.read.CompoDetails;
import com.archive.backend.event.read.CompoResult;
import com.archive.backend.event.read.EventCatalogItem;
import com.archive.backend.event.read.EventCompo;
import com.archive.backend.event.read.EventCompoEntry;
import com.archive.backend.event.read.EventDetails;
import com.archive.backend.event.read.EventParticipations;
import com.archive.backend.event.read.EventYear;
import com.archive.backend.event.web.dto.CompoDetailsDto;
import com.archive.backend.event.web.dto.CompoEntryCorrectionDto;
import com.archive.backend.event.web.dto.CompoEntryDto;
import com.archive.backend.event.web.dto.CompoEntryRequestDto;
import com.archive.backend.event.web.dto.CompoRequestDto;
import com.archive.backend.event.web.dto.CompoResultsDto;
import com.archive.backend.event.web.dto.EventCatalogItemDto;
import com.archive.backend.event.web.dto.EventDetailsDto;
import com.archive.backend.event.web.dto.EventRequestDto;
import com.archive.backend.event.web.dto.EventYearDto;
import com.archive.backend.event.web.dto.SoftwareCompoEntriesDto;
import com.archive.backend.geo.domain.CityId;
import com.archive.backend.geo.domain.CountryId;
import com.archive.backend.geo.domain.LocationDraft;
import com.archive.backend.shared.domain.Language;
import com.archive.backend.shared.domain.error.InvalidValueException;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.software.web.mapper.SoftwareWebMapper;
import com.archive.backend.user.domain.Actor;
import java.time.Year;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.springframework.data.domain.Pageable;

/**
 * Requests → commands and queries, read models → DTOs. Empty texts are unknown ({@code null}); a missing title is a
 * blank one, refused as such.
 */
@Mapper(componentModel = "spring", uses = SoftwareWebMapper.class)
public interface EventWebMapper {

    EventCatalogItemDto toCatalogItem(EventCatalogItem item);

    EventYearDto toYear(EventYear year);

    EventDetailsDto toDetails(EventDetails details);

    CompoResultsDto toCompoResults(EventCompo compo);

    CompoResultsDto.EntryDto toCompoResultsEntry(EventCompoEntry entry);

    CompoDetailsDto toCompo(CompoDetails compo);

    CompoEntryDto toEntry(CompoResult result);

    SoftwareCompoEntriesDto toParticipations(EventParticipations participations);

    default ListEventsQuery toListQuery(
            @Nullable Integer year,
            @Nullable String kind,
            @Nullable String order,
            Pageable pageable,
            Language language) {
        return new ListEventsQuery(
                year == null ? null : Year.of(year),
                kind == null ? null : EventKind.of(kind),
                order == null ? EventOrder.DATE : EventOrder.of(order),
                pageable,
                language);
    }

    default CreateEventCommand toCreate(Actor actor, EventRequestDto r) {
        return new CreateEventCommand(
                actor,
                new EventTitle(orBlank(r.title())),
                EventKind.of(orBlank(r.kind())),
                format(r.format()),
                dates(r),
                description(r.description()),
                website(r.website()),
                locations(r.locations()));
    }

    default UpdateEventCommand toUpdate(Actor actor, UUID id, EventRequestDto r) {
        return new UpdateEventCommand(
                actor,
                new EventId(id),
                new EventTitle(orBlank(r.title())),
                EventKind.of(orBlank(r.kind())),
                format(r.format()),
                dates(r),
                description(r.description()),
                website(r.website()),
                locations(r.locations()));
    }

    default CreateCompoCommand toCreateCompo(Actor actor, UUID event, CompoRequestDto r) {
        return new CreateCompoCommand(
                actor,
                new EventId(event),
                new CompoTitle(orBlank(r.title())),
                type(r.type()),
                resultsUrl(r.resultsUrl()));
    }

    default UpdateCompoCommand toUpdateCompo(Actor actor, UUID event, UUID compo, CompoRequestDto r) {
        return new UpdateCompoCommand(
                actor,
                new EventId(event),
                new CompoId(compo),
                new CompoTitle(orBlank(r.title())),
                type(r.type()),
                resultsUrl(r.resultsUrl()));
    }

    default EnterWorkCommand toEnter(Actor actor, UUID event, UUID compo, CompoEntryRequestDto r) {
        UUID software = r.software();
        if (software == null) {
            throw new InvalidValueException("compo.software-required", "Choose the work entered.");
        }
        return new EnterWorkCommand(
                actor,
                new EventId(event),
                new CompoId(compo),
                new SoftwareId(software),
                place(r.place()),
                notes(r.notes()));
    }

    default CorrectEntryCommand toCorrect(Actor actor, UUID event, UUID compo, UUID entry, CompoEntryCorrectionDto r) {
        return new CorrectEntryCommand(
                actor,
                new EventId(event),
                new CompoId(compo),
                new CompoEntryId(entry),
                place(r.place()),
                notes(r.notes()));
    }

    private static String orBlank(@Nullable String value) {
        return value == null ? "" : value;
    }

    private static @Nullable String text(@Nullable String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static @Nullable EventFormat format(@Nullable String format) {
        return format == null ? null : EventFormat.of(format);
    }

    private static EventDates dates(EventRequestDto r) {
        Integer year = r.year();
        return new EventDates(r.startDate(), r.endDate(), year == null ? null : Year.of(year));
    }

    private static @Nullable EventDescription description(@Nullable String description) {
        String text = text(description);
        return text == null ? null : new EventDescription(text);
    }

    private static @Nullable EventWebsite website(@Nullable String website) {
        String text = text(website);
        return text == null ? null : new EventWebsite(text);
    }

    private static List<LocationDraft> locations(@Nullable List<EventRequestDto.LocationDto> locations) {
        return locations == null
                ? List.of()
                : locations.stream()
                        .map(location -> {
                            UUID country = location.country();
                            UUID city = location.city();
                            return new LocationDraft(
                                    country == null ? null : new CountryId(country),
                                    city == null ? null : new CityId(city),
                                    Boolean.TRUE.equals(location.primary()));
                        })
                        .toList();
    }

    private static @Nullable CompoType type(@Nullable String type) {
        return type == null ? null : CompoType.of(type);
    }

    private static @Nullable ResultsUrl resultsUrl(@Nullable String url) {
        String text = text(url);
        return text == null ? null : new ResultsUrl(text);
    }

    private static @Nullable Placement place(@Nullable Integer place) {
        return place == null ? null : new Placement(place);
    }

    private static @Nullable EntryNotes notes(@Nullable String notes) {
        String text = text(notes);
        return text == null ? null : new EntryNotes(text);
    }
}
