import {type ReactNode, useState} from 'react';
import {type BusinessError, type BusinessMessages, splitRefusal, unedited} from '@/shared/api';
import {type EventDraft, type EventFormErrors, type EventFormValues, toEventFormValues, validateEventForm} from './event-form';
import {EventFormContext, type EventFormRefusals, type EventFormState} from './event-form-context';

export interface EventFormProviderProps {
    /** Called only with values that pass the format rules. */
    readonly onSubmit: (draft: EventDraft) => void;
    readonly initial?: EventFormValues;
    readonly busy?: boolean;
    /** Why the last submit was refused (docs/error-handling.md). */
    readonly error?: BusinessError | undefined;
    /** The slice's texts for the codes of its business errors. */
    readonly messages?: BusinessMessages;
    readonly children: ReactNode;
}

const FIELDS = ['title', 'kind', 'format', 'startDate', 'endDate', 'year', 'description', 'website', 'locations'] as const satisfies readonly (keyof EventFormValues)[];

function withoutErrorOf(errors: EventFormErrors, field: keyof EventFormValues): EventFormErrors {
    return Object.fromEntries(Object.entries(errors).filter(([key]) => key !== field));
}

/**
 * The values of an event form, their format rules and why the last submit was refused. An online event keeps no
 * venues: the venues it had are dropped only once the editor confirms it.
 */
export function EventFormProvider({onSubmit, initial, busy = false, error, messages = {}, children}: EventFormProviderProps) {
    const [values, setValues] = useState<EventFormValues>(() => initial ?? toEventFormValues());
    const [errors, setErrors] = useState<EventFormErrors>({});
    const [pending, setPending] = useState<EventDraft | null>(null);
    // Fields edited since the refusal arrived: their refusal no longer applies. A new refusal starts afresh.
    const [edited, setEdited] = useState<{readonly error: BusinessError | undefined; readonly fields: ReadonlySet<string>}>({error, fields: new Set()});
    if (edited.error !== error) {
        setEdited({error, fields: new Set()});
    }

    const refusal = splitRefusal(error, messages, FIELDS);
    const refusals: EventFormRefusals = unedited(refusal.fields, edited.fields);

    function edit(field: keyof EventFormValues, next: Partial<EventFormValues>) {
        setValues((current) => ({...current, ...next}));
        setErrors((current) => withoutErrorOf(current, field));
        setEdited((current) => (current.fields.has(field) ? current : {...current, fields: new Set([...current.fields, field])}));
    }

    const state: EventFormState = {
        values,
        errors,
        refusals,
        change: (field) => (value) => {
            edit(field, {[field]: value});
        },
        changeLocations: (locations) => {
            edit('locations', {locations});
        },
        submit: () => {
            const result = validateEventForm(values);
            if (!result.ok) {
                setErrors(result.errors);
                return;
            }
            setErrors({});
            if (result.draft.format === 'online' && values.locations.length > 0) {
                setPending(result.draft);
            } else {
                onSubmit(result.draft);
            }
        },
        venuesToRemove: pending === null ? null : values.locations.length,
        confirmVenues: () => {
            if (pending !== null) {
                setPending(null);
                setValues((current) => ({...current, locations: []}));
                onSubmit(pending);
            }
        },
        keepVenues: () => {
            setPending(null);
        },
        busy,
        error: refusal.form,
    };

    return <EventFormContext value={state}>{children}</EventFormContext>;
}
