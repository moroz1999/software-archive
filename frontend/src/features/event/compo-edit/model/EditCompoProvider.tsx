import type {ReactNode} from 'react';
import {useMutation, useQueryClient} from '@tanstack/react-query';
import {useTranslation} from 'react-i18next';
import {type CompoDetails, type CompoDraft, CompoFormProvider, EVENT_QUERY_KEY, eventChangeMessages, toCompoFormValues, updateCompo} from '@/entities/events';
import {businessErrorOf} from '@/shared/api';

export interface EditCompoProviderProps {
    readonly compo: CompoDetails;
    readonly onSaved: () => void;
    readonly children: ReactNode;
}

/** Saving a compo's title, type and source; its entries stay. Everything showing it goes stale once saved. */
export function EditCompoProvider({compo, onSaved, children}: EditCompoProviderProps) {
    const {t} = useTranslation();
    const queryClient = useQueryClient();
    const {mutate, isPending, error} = useMutation({
        mutationFn: (draft: CompoDraft) => updateCompo(compo.event.id, compo.id, draft),
        onSuccess: async () => {
            await queryClient.invalidateQueries({queryKey: EVENT_QUERY_KEY, refetchType: 'none'});
            onSaved();
        },
    });
    return (
        <CompoFormProvider initial={toCompoFormValues(compo)} onSubmit={mutate} busy={isPending} error={businessErrorOf(error)} messages={eventChangeMessages(t)}>
            {children}
        </CompoFormProvider>
    );
}
