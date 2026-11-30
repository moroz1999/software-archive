import {type LocationDraft, locationProblem, type LocationValue, toLocationDraft, toLocationValue} from '@/shared/lib/form-rules';
import {type TitleProblem, titleProblem} from '@/shared/lib/form-rules';
import type {EventDetails, EventFormat, EventKind} from './event';

/** What the event form holds while it is being filled; an empty text is not known. */
export interface EventFormValues {
    readonly title: string;
    readonly kind: EventKind;
    /** Empty while the format is not known. */
    readonly format: EventFormat | '';
    readonly startDate: string;
    readonly endDate: string;
    /** The year of an event whose start is not known; taken from the start once it is. */
    readonly year: string;
    readonly description: string;
    readonly website: string;
    readonly locations: readonly LocationValue[];
}

/** An event to be created or saved, as the form produced it. */
export interface EventDraft {
    readonly title: string;
    readonly kind: EventKind;
    readonly format: EventFormat | null;
    readonly startDate: string | null;
    readonly endDate: string | null;
    readonly year: number | null;
    readonly description: string | null;
    readonly website: string | null;
    readonly locations: readonly LocationDraft[];
}

export interface EventFormErrors {
    readonly title?: TitleProblem;
    readonly year?: 'invalid';
    readonly endDate?: 'before-start';
    readonly website?: 'invalid';
    /** The problem of each location by its row; null for a location without one. */
    readonly locations?: readonly ('country-required' | null)[];
}

export type EventFormResult =
    | {readonly ok: true; readonly draft: EventDraft}
    | {readonly ok: false; readonly errors: EventFormErrors};

const YEAR = /^\d{4}$/u;
const WEB_ADDRESS = /^https?:\/\/[^\s/?#]+/iu;

function orNull(text: string): string | null {
    return text.trim() === '' ? null : text.trim();
}

/** The year kept apart: only while the start is unknown. */
function yearOf(values: EventFormValues): number | null {
    return values.startDate === '' && YEAR.test(values.year) ? Number(values.year) : null;
}

function endProblem(values: EventFormValues): 'before-start' | undefined {
    if (values.endDate === '') {
        return undefined;
    }
    const year = yearOf(values);
    const beforeStart = values.startDate !== '' && values.endDate < values.startDate;
    const beforeYear = year !== null && Number(values.endDate.slice(0, 4)) < year;
    return beforeStart || beforeYear ? 'before-start' : undefined;
}

/**
 * Checks the format rules of the form (docs/domain/events.md): a title, a year of four digits, an end not before the
 * start nor the year, a website of http or https. An online event keeps no venues, so its locations are not checked.
 */
export function validateEventForm(values: EventFormValues): EventFormResult {
    const online = values.format === 'online';
    const title = titleProblem(values.title) ?? undefined;
    const year = values.startDate === '' && values.year !== '' && !YEAR.test(values.year) ? 'invalid' : undefined;
    const endDate = endProblem(values);
    const website = values.website.trim() !== '' && !WEB_ADDRESS.test(values.website.trim()) ? 'invalid' : undefined;
    const locations = online ? [] : values.locations.map(locationProblem);
    const locationsWrong = locations.some((problem) => problem !== null);
    if (title !== undefined || year !== undefined || endDate !== undefined || website !== undefined || locationsWrong) {
        return {
            ok: false,
            errors: {
                ...(title === undefined ? {} : {title}),
                ...(year === undefined ? {} : {year}),
                ...(endDate === undefined ? {} : {endDate}),
                ...(website === undefined ? {} : {website}),
                ...(locationsWrong ? {locations} : {}),
            },
        };
    }
    return {
        ok: true,
        draft: {
            title: values.title,
            kind: values.kind,
            format: values.format === '' ? null : values.format,
            startDate: orNull(values.startDate),
            endDate: orNull(values.endDate),
            year: yearOf(values),
            description: orNull(values.description),
            website: orNull(values.website),
            locations: online ? [] : values.locations.map(toLocationDraft),
        },
    };
}

/** The form values of an existing event, or of an empty form: a demoparty of unknown format. */
export function toEventFormValues(event?: EventDetails): EventFormValues {
    return {
        title: event?.title ?? '',
        kind: event?.kind ?? 'demoparty',
        format: event?.format ?? '',
        startDate: event?.startDate ?? '',
        endDate: event?.endDate ?? '',
        year: event?.year === null || event?.year === undefined ? '' : String(event.year),
        description: event?.description ?? '',
        website: event?.website ?? '',
        locations: event?.locations.map(toLocationValue) ?? [],
    };
}
