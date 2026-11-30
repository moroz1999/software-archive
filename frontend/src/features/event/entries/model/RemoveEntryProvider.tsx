import type {ReactNode} from 'react';
import {useMutation, useQueryClient} from '@tanstack/react-query';
import {useTranslation} from 'react-i18next';
import {EVENT_QUERY_KEY, eventChangeMessages, removeEntry} from '@/entities/events';
import {businessErrorMessage, businessErrorOf} from '@/shared/api';
import {RemoveEntryContext, type RemoveEntryState} from './remove-entry-context';

export interface RemoveEntryProviderProps {
    readonly event: string;
    readonly compo: string;
    readonly entry: string;
    readonly children: ReactNode;
}

/** Removing one entry from the results: the results, the winners and the results of the work load again. */
export function RemoveEntryProvider({event, compo, entry, children}: RemoveEntryProviderProps) {
    const {t} = useTranslation();
    const queryClient = useQueryClient();
    const {mutate, isPending, isSuccess, error} = useMutation({
        mutationFn: () => removeEntry(event, compo, entry),
        onSuccess: () => queryClient.invalidateQueries({queryKey: EVENT_QUERY_KEY}),
    });
    const businessError = businessErrorOf(error);
    const state: RemoveEntryState = {
        remove: () => {
            mutate();
        },
        removing: isPending,
        removed: isSuccess,
        error: businessError === undefined ? undefined : businessErrorMessage(businessError, eventChangeMessages(t)),
    };
    return <RemoveEntryContext value={state}>{children}</RemoveEntryContext>;
}
