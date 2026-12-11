import {api, apiError, type components} from '@/shared/api';
import type {JournalFilter} from '../model/journal-filter';

/** Actions on one page of the journal. */
const PAGE_SIZE = 50;

/** A page of the journal: `GET /api/journal`, with the search and the kind when chosen. */
export async function fetchJournalPage(filter: JournalFilter, signal: AbortSignal): Promise<components['schemas']['PagedModelJournalEntryDto']> {
    const query = {page: filter.page, size: PAGE_SIZE, ...(filter.user === null ? {} : {user: filter.user}), ...(filter.type === null ? {} : {type: filter.type})};
    const {data, error, response} = await api.GET('/api/journal', {params: {query}, signal});
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data;
}
