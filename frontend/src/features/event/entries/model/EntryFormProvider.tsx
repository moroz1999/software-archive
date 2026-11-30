import {type ReactNode, useState} from 'react';
import {useMutation, useQueryClient} from '@tanstack/react-query';
import {useTranslation} from 'react-i18next';
import {correctEntry, type CompoEntry, type EntryCorrection, enterWork, EVENT_QUERY_KEY, eventChangeMessages} from '@/entities/events';
import {businessErrorOf, splitRefusal, unedited} from '@/shared/api';
import {type EntryFormErrors, type EntryFormValues, validateEntry} from './entry-form';
import {EntryFormContext, type EntryFormState} from './entry-form-context';

export interface EntryFormProviderProps {
    readonly event: string;
    readonly compo: string;
    /** The entry to correct; none to enter a work. */
    readonly entry?: CompoEntry;
    /** Called once the entry is saved. */
    readonly onSaved: () => void;
    readonly children: ReactNode;
}

const FIELDS = ['software', 'place', 'notes'] as const;

/**
 * Enters a work in a compo, or corrects the place and the notes of one entry. Once saved, the results, the winners
 * and the results of the work load again.
 */
export function EntryFormProvider({event, compo, entry, onSaved, children}: EntryFormProviderProps) {
    const {t} = useTranslation();
    const queryClient = useQueryClient();
    const [values, setValues] = useState<EntryFormValues>({
        work: null,
        place: entry?.place === null || entry?.place === undefined ? '' : String(entry.place),
        notes: entry?.notes ?? '',
    });
    const [errors, setErrors] = useState<EntryFormErrors>({});
    const {mutate, isPending, error} = useMutation({
        mutationFn: async ({work, correction}: {readonly work: string | null; readonly correction: EntryCorrection}) => {
            if (entry === undefined) {
                await enterWork(event, compo, {software: work ?? '', ...correction});
            } else {
                await correctEntry(event, compo, entry.id, correction);
            }
        },
        onSuccess: async () => {
            await queryClient.invalidateQueries({queryKey: EVENT_QUERY_KEY});
            onSaved();
        },
    });
    const businessError = businessErrorOf(error);
    const [edited, setEdited] = useState<{readonly error: typeof businessError; readonly fields: ReadonlySet<string>}>({error: businessError, fields: new Set()});
    if (edited.error !== businessError) {
        setEdited({error: businessError, fields: new Set()});
    }
    const refusal = splitRefusal(businessError, eventChangeMessages(t), FIELDS);
    const {software, ...rest} = unedited(refusal.fields, edited.fields);

    function markEdited(field: string) {
        setEdited((current) => (current.fields.has(field) ? current : {...current, fields: new Set([...current.fields, field])}));
    }

    const state: EntryFormState = {
        values,
        errors,
        refusals: {...rest, ...(software === undefined ? {} : {work: software})},
        chooseWork: (work) => {
            setValues((current) => ({...current, work}));
            setErrors((current) => (current.place === undefined ? {} : {place: current.place}));
            markEdited('software');
        },
        change: (field) => (value) => {
            setValues((current) => ({...current, [field]: value}));
            setErrors((current) => Object.fromEntries(Object.entries(current).filter(([key]) => key !== field)));
            markEdited(field);
        },
        submit: () => {
            const result = validateEntry(values, entry === undefined);
            if (result.ok) {
                setErrors({});
                mutate({work: values.work?.id ?? null, correction: result.correction});
            } else {
                setErrors(result.errors);
            }
        },
        busy: isPending,
        error: refusal.form,
    };

    return <EntryFormContext value={state}>{children}</EntryFormContext>;
}
