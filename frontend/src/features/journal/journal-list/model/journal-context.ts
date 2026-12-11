import type {UseQueryResult} from '@tanstack/react-query';
import type {components} from '@/shared/api';
import {createRequiredContext} from '@/shared/lib/context';
import type {JournalFilter} from './journal-filter';

export interface JournalState {
    /** What the address asks the journal to show. */
    readonly filter: JournalFilter;
    readonly actions: UseQueryResult<components['schemas']['PagedModelJournalEntryDto']>;
    /** Another search or page has been loading over the shown actions for a while: the controls are locked. */
    readonly changing: boolean;
    /** Goes to the address of another search or page. */
    readonly show: (filter: JournalFilter) => void;
}

/** The journal's filter and query, for the blocks inside a JournalProvider. */
export const [JournalContext, useJournal] = createRequiredContext<JournalState>('Journal');
