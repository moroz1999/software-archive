import {keepPreviousData, queryOptions} from '@tanstack/react-query';
import {fetchCompo, fetchCompoEntries, fetchCompoResults, fetchEvent, fetchSoftwareCompoEntries} from './event-api';

/** The common prefix of every query of events, compos and results: a change of one makes them all stale. */
export const EVENT_QUERY_KEY = ['event'] as const;

/** One event, the block at the top of its page. */
export function eventDetailsQuery(id: string) {
    return queryOptions({queryKey: [...EVENT_QUERY_KEY, 'details', id], queryFn: ({signal}) => fetchEvent(id, signal)});
}

/** Every compo of an event with all its works, under its header. */
export function eventCompoResultsQuery(event: string) {
    return queryOptions({queryKey: [...EVENT_QUERY_KEY, 'results', event], queryFn: ({signal}) => fetchCompoResults(event, signal)});
}

/** One compo, the top of its editing. */
export function compoDetailsQuery(event: string, compo: string) {
    return queryOptions({queryKey: [...EVENT_QUERY_KEY, 'compo', event, compo], queryFn: ({signal}) => fetchCompo(event, compo, signal)});
}

/** A page of the entries of a compo, on its editing; another page keeps the shown one until its own arrives. */
export function compoEntriesQuery(event: string, compo: string, page: number) {
    return queryOptions({
        queryKey: [...EVENT_QUERY_KEY, 'entries', event, compo, page],
        queryFn: ({signal}) => fetchCompoEntries(event, compo, page, signal),
        placeholderData: keepPreviousData,
    });
}

/** The competition results of a work, for its page. */
export function softwareCompoEntriesQuery(software: string) {
    return queryOptions({
        queryKey: [...EVENT_QUERY_KEY, 'software', software],
        queryFn: ({signal}) => fetchSoftwareCompoEntries(software, signal),
    });
}
