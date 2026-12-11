import {keepPreviousData, queryOptions} from '@tanstack/react-query';
import type {JournalFilter} from '../model/journal-filter';
import {fetchJournalPage} from './journal-api';

/** A page of the journal of a search; another search or page keeps the shown one until its own arrives. */
export function journalQuery(filter: JournalFilter) {
    return queryOptions({
        queryKey: ['journal', 'list', filter],
        queryFn: ({signal}) => fetchJournalPage(filter, signal),
        placeholderData: keepPreviousData,
    });
}
