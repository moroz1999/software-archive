import type {ReactNode} from 'react';
import {useMutation, useQueryClient} from '@tanstack/react-query';
import {useTranslation} from 'react-i18next';
import {EVENT_QUERY_KEY, eventChangeMessages, type EventDetails, type EventDraft, EventFormProvider, toEventFormValues, updateEvent} from '@/entities/events';
import {businessErrorOf} from '@/shared/api';

export interface EditEventProviderProps {
    readonly event: EventDetails;
    readonly onSaved: () => void;
    readonly children: ReactNode;
}

/** Saving changes of an event: the form inside starts from its values; what shows it goes stale once saved. */
export function EditEventProvider({event, onSaved, children}: EditEventProviderProps) {
    const {t} = useTranslation();
    const queryClient = useQueryClient();
    const {mutate, isPending, error} = useMutation({
        mutationFn: (draft: EventDraft) => updateEvent(event.id, draft),
        onSuccess: async () => {
            await queryClient.invalidateQueries({queryKey: EVENT_QUERY_KEY, refetchType: 'none'});
            onSaved();
        },
    });
    return (
        <EventFormProvider initial={toEventFormValues(event)} onSubmit={mutate} busy={isPending} error={businessErrorOf(error)} messages={eventChangeMessages(t)}>
            {children}
        </EventFormProvider>
    );
}
