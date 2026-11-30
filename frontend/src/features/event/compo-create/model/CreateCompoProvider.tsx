import type {ReactNode} from 'react';
import {useMutation, useQueryClient} from '@tanstack/react-query';
import {useTranslation} from 'react-i18next';
import {createCompo, type CompoDraft, CompoFormProvider, EVENT_QUERY_KEY, eventChangeMessages} from '@/entities/events';
import {businessErrorOf} from '@/shared/api';

export interface CreateCompoProviderProps {
    readonly event: string;
    readonly onCreated: (id: string) => void;
    readonly children: ReactNode;
}

/** Adding a compo to an event: the event's compos go stale once it is added. */
export function CreateCompoProvider({event, onCreated, children}: CreateCompoProviderProps) {
    const {t} = useTranslation();
    const queryClient = useQueryClient();
    const {mutate, isPending, error} = useMutation({
        mutationFn: (draft: CompoDraft) => createCompo(event, draft),
        onSuccess: async (id) => {
            await queryClient.invalidateQueries({queryKey: EVENT_QUERY_KEY, refetchType: 'none'});
            onCreated(id);
        },
    });
    return (
        <CompoFormProvider onSubmit={mutate} busy={isPending} error={businessErrorOf(error)} messages={eventChangeMessages(t)}>
            {children}
        </CompoFormProvider>
    );
}
