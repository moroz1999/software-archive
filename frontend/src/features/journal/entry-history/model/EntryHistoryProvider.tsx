import type {ReactNode} from 'react';
import {useQuery} from '@tanstack/react-query';
import {entryHistoryQuery} from '../api/entry-history-queries';
import {EntryHistoryContext} from './entry-history-context';
import type {JournaledEntry} from './journaled-entry';

export interface EntryHistoryProviderProps {
    readonly entry: JournaledEntry;
    /** The block has come into view: only then is the history asked for (docs/data-loading.md). */
    readonly enabled: boolean;
    readonly children: ReactNode;
}

/** The history of an entry, asked for once its block comes into view. */
export function EntryHistoryProvider({entry, enabled, children}: EntryHistoryProviderProps) {
    const query = useQuery({...entryHistoryQuery(entry), enabled});
    return <EntryHistoryContext value={{query}}>{children}</EntryHistoryContext>;
}
