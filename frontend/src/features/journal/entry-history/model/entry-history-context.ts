import type {UseQueryResult} from '@tanstack/react-query';
import type {components} from '@/shared/api';
import {createRequiredContext} from '@/shared/lib/context';

export interface EntryHistoryState {
    readonly query: UseQueryResult<readonly components['schemas']['HistoryLineDto'][]>;
}

export const [EntryHistoryContext, useEntryHistory] = createRequiredContext<EntryHistoryState>('EntryHistory');
