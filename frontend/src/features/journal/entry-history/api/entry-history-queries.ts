import {queryOptions} from '@tanstack/react-query';
import type {JournaledEntry} from '../model/journaled-entry';
import {fetchEntryHistory} from './entry-history-api';

/** The history of an entry, a block at the bottom of its page. */
export function entryHistoryQuery(entry: JournaledEntry) {
    return queryOptions({
        queryKey: ['journal', entry.type, entry.id],
        queryFn: ({signal}) => fetchEntryHistory(entry, signal),
    });
}
