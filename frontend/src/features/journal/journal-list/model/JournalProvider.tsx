import {type ReactNode, useMemo} from 'react';
import {useQuery} from '@tanstack/react-query';
import {useNavigate, useSearchParams} from 'react-router';
import {useLoadingLock} from '@/shared/lib/loading';
import {journalQuery} from '../api/journal-queries';
import {JournalContext} from './journal-context';
import {type JournalFilter, journalHref, parseJournalFilter} from './journal-filter';

/**
 * Holds the journal's filter, read from the address, and its query; takes over the call its route preloaded. A
 * search is changed by going to its address, so it can be shared and the back button works.
 */
export function JournalProvider({children}: {readonly children: ReactNode}) {
    const [search] = useSearchParams();
    const navigate = useNavigate();
    const filter = useMemo(() => parseJournalFilter(search), [search]);
    const actions = useQuery(journalQuery(filter));
    const changing = useLoadingLock(actions.isPlaceholderData || actions.isRefetching);

    const state = useMemo(() => ({
        filter,
        actions,
        changing,
        show: (next: JournalFilter) => {
            void navigate(journalHref(next), {preventScrollReset: true});
        },
    }), [filter, actions, changing, navigate]);

    return <JournalContext value={state}>{children}</JournalContext>;
}
