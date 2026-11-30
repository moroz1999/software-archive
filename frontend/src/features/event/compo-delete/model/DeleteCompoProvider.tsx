import type {ReactNode} from 'react';
import {useMutation, useQueryClient} from '@tanstack/react-query';
import {useTranslation} from 'react-i18next';
import {deleteCompo, EVENT_QUERY_KEY, eventChangeMessages} from '@/entities/events';
import {businessErrorMessage, businessErrorOf} from '@/shared/api';
import {DeleteCompoContext, type DeletedCompo, type DeleteCompoState} from './delete-compo-context';

export interface DeleteCompoProviderProps {
    readonly compo: DeletedCompo;
    readonly onDeleted: () => void;
    readonly children: ReactNode;
}

/** Deleting a compo without entries: its event's compos go stale once it is gone. */
export function DeleteCompoProvider({compo, onDeleted, children}: DeleteCompoProviderProps) {
    const {t} = useTranslation();
    const queryClient = useQueryClient();
    const {mutate, isPending, isSuccess, error} = useMutation({
        mutationFn: () => deleteCompo(compo.event, compo.id),
        onSuccess: async () => {
            await queryClient.invalidateQueries({queryKey: EVENT_QUERY_KEY, refetchType: 'none'});
            onDeleted();
        },
    });
    const businessError = businessErrorOf(error);
    const state: DeleteCompoState = {
        compo,
        remove: () => {
            mutate();
        },
        deleting: isPending,
        deleted: isSuccess,
        error: businessError === undefined ? undefined : businessErrorMessage(businessError, eventChangeMessages(t)),
    };
    return <DeleteCompoContext value={state}>{children}</DeleteCompoContext>;
}
