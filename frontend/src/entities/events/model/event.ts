import {type components, NotFoundError} from '@/shared/api';
import {isUuid} from '@/shared/lib/uuid';

type Schemas = components['schemas'];

/** One event with everything shown at the top of its page. */
export type EventDetails = Schemas['EventDetailsDto'];
export type EventKind = Schemas['EventKind'];
export type EventFormat = Schemas['EventFormat'];
/** A compo of an event under its official title, with all its works ranked by place. */
export type CompoResults = Schemas['CompoResultsDto'];
/** One compo with its event, for the top of its editing. */
export type CompoDetails = Schemas['CompoDetailsDto'];
export type CompoType = Schemas['CompoType'];
/** One entry of the results: a work as it is now, its place when one is recorded. */
export type CompoEntry = Schemas['CompoEntryDto'];
export type CompoEntryPage = Schemas['PagedModelCompoEntryDto'];
/** The compos of one event a work entered. */
export type SoftwareCompoEntries = Schemas['SoftwareCompoEntriesDto'];
/** The dates of an event as precisely as they are known. */
export interface EventDates {
    readonly startDate: string | null;
    readonly endDate: string | null;
    readonly year: number | null;
}

/** The id of a page's event from its URL; one that cannot be an id means the page does not exist. */
export function requireEventId(raw: string | undefined): string {
    if (raw === undefined || !isUuid(raw)) {
        throw new NotFoundError('event.not-found');
    }
    return raw;
}

/** The id of a page's compo from its URL; one that cannot be an id means the page does not exist. */
export function requireCompoId(raw: string | undefined): string {
    if (raw === undefined || !isUuid(raw)) {
        throw new NotFoundError('compo.not-found');
    }
    return raw;
}
