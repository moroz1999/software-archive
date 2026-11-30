import {EVENTS_PATH, type EventKind} from '@/entities/events';
import {eventKindValues} from '@/shared/api';
import {pageParam, parsePageParam} from '@/shared/lib/page-param';

/** What the event catalog shows: a year, a kind, the order and its page, counted from 0. */
export interface EventCatalogFilter {
    readonly year: number | null;
    readonly kind: EventKind | null;
    /** By title instead of the newest first. */
    readonly byTitle: boolean;
    readonly page: number;
}

/** The filter in the address of the catalog; anything that cannot be a filter is left out. */
export function parseEventCatalogFilter(search: URLSearchParams): EventCatalogFilter {
    const year = search.get('year');
    return {
        year: year !== null && /^\d{4}$/u.test(year) ? Number(year) : null,
        kind: eventKindValues.find((known) => known === search.get('kind')) ?? null,
        byTitle: search.get('order') === 'title',
        page: parsePageParam(search.get('page')),
    };
}

/** The address of the catalog showing the filter; what is not filtered, the default order and the first page are left out. */
export function eventCatalogHref(filter: EventCatalogFilter): string {
    const search = new URLSearchParams();
    const params = [
        ['year', filter.year === null ? null : String(filter.year)],
        ['kind', filter.kind],
        ['order', filter.byTitle ? 'title' : null],
        ['page', pageParam(filter.page)],
    ] as const;
    for (const [key, value] of params) {
        if (value !== null) {
            search.set(key, value);
        }
    }
    const query = search.toString();
    return query === '' ? EVENTS_PATH : `${EVENTS_PATH}?${query}`;
}
