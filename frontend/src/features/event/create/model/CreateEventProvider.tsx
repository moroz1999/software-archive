import type {ReactNode} from 'react';
import {useMutation, useQueryClient} from '@tanstack/react-query';
import {useTranslation} from 'react-i18next';
import {createEvent, EVENT_QUERY_KEY, eventChangeMessages, EventFormProvider} from '@/entities/events';
import {businessErrorOf} from '@/shared/api';

export interface CreateEventProviderProps {
    readonly onCreated: (id: string) => void;
    readonly children: ReactNode;
}

/** Adding an event: the form inside sends its draft here; the catalog goes stale once it is added. */
export function CreateEventProvider({onCreated, children}: CreateEventProviderProps) {
    const {t} = useTranslation();
    const queryClient = useQueryClient();
    const {mutate, isPending, error} = useMutation({
        mutationFn: createEvent,
        onSuccess: async (id) => {
            await queryClient.invalidateQueries({queryKey: EVENT_QUERY_KEY, refetchType: 'none'});
            onCreated(id);
        },
    });
    return (
        <EventFormProvider onSubmit={mutate} busy={isPending} error={businessErrorOf(error)} messages={eventChangeMessages(t)}>
            {children}
        </EventFormProvider>
    );
}
