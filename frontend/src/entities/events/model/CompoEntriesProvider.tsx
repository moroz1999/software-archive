import {type ReactNode, useMemo} from 'react';
import {useQuery} from '@tanstack/react-query';
import {useLoadingLock} from '@/shared/lib/loading';
import {compoEntriesQuery} from '../api/event-queries';
import {CompoEntriesContext} from './details-context';

export interface CompoEntriesProviderProps {
    readonly event: string;
    readonly compo: string;
    /** The page of the results, counted from 0. */
    readonly page: number;
    readonly children: ReactNode;
}

/** Loads a page of the results of a compo for the block inside; another page keeps the shown one until it comes. */
export function CompoEntriesProvider({event, compo, page, children}: CompoEntriesProviderProps) {
    const entries = useQuery(compoEntriesQuery(event, compo, page));
    const changing = useLoadingLock(entries.isPlaceholderData || entries.isRefetching);
    const state = useMemo(() => ({page, entries, changing}), [page, entries, changing]);
    return <CompoEntriesContext value={state}>{children}</CompoEntriesContext>;
}
