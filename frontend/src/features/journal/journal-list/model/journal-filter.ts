import type {components} from '@/shared/api';
import {MANAGEMENT_JOURNAL_PATH} from '@/shared/config';
import {pageParam, parsePageParam} from '@/shared/lib/page-param';

export type JournalEntryType = components['schemas']['JournalEntryType'];

/** The kinds of entries the journal keeps, in the order the filter offers them. */
export const JOURNAL_ENTRY_TYPES: readonly JournalEntryType[] = ['software', 'release', 'person', 'group', 'label', 'category', 'event'];

/** What the journal shows: the actions of users whose name holds the search, on entries of a kind, a page from 0. */
export interface JournalFilter {
    readonly user: string | null;
    readonly type: JournalEntryType | null;
    readonly page: number;
}

function entryType(value: string | null): JournalEntryType | null {
    return JOURNAL_ENTRY_TYPES.find((type) => type === value) ?? null;
}

/** The filter in the address of the journal; a search of nothing and an unknown kind are none. */
export function parseJournalFilter(search: URLSearchParams): JournalFilter {
    const user = search.get('user')?.trim() ?? '';
    return {user: user === '' ? null : user, type: entryType(search.get('type')), page: parsePageParam(search.get('page'))};
}

/** The address of the journal showing the filter; no search, no kind and the first page are left out. */
export function journalHref(filter: JournalFilter): string {
    const search = new URLSearchParams();
    for (const [key, value] of [['user', filter.user], ['type', filter.type], ['page', pageParam(filter.page)]] as const) {
        if (value !== null) {
            search.set(key, value);
        }
    }
    const query = search.toString();
    return query === '' ? MANAGEMENT_JOURNAL_PATH : `${MANAGEMENT_JOURNAL_PATH}?${query}`;
}
