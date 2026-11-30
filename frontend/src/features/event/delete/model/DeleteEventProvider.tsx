import type {ReactNode} from 'react';
import {useMutation, useQueryClient} from '@tanstack/react-query';
import {useTranslation} from 'react-i18next';
import {deleteEvent, EVENT_QUERY_KEY, eventChangeMessages} from '@/entities/events';
import {businessErrorMessage, businessErrorOf} from '@/shared/api';
import {DeleteEventContext, type DeletedEvent, type DeleteEventState} from './delete-event-context';

export interface DeleteEventProviderProps {
    readonly event: DeletedEvent;
    readonly onDeleted: () => void;
    readonly children: ReactNode;
}

/** Deleting an event without compos: the catalog goes stale once it is gone. */
export function DeleteEventProvider({event, onDeleted, children}: DeleteEventProviderProps) {
    const {t} = useTranslation();
    const queryClient = useQueryClient();
    const {mutate, isPending, isSuccess, error} = useMutation({
        mutationFn: () => deleteEvent(event.id),
        onSuccess: async () => {
            await queryClient.invalidateQueries({queryKey: EVENT_QUERY_KEY, refetchType: 'none'});
            onDeleted();
        },
    });
    const businessError = businessErrorOf(error);
    const state: DeleteEventState = {
        event,
        remove: () => {
            mutate();
        },
        deleting: isPending,
        deleted: isSuccess,
        error: businessError === undefined ? undefined : businessErrorMessage(businessError, eventChangeMessages(t)),
    };
    return <DeleteEventContext value={state}>{children}</DeleteEventContext>;
}
