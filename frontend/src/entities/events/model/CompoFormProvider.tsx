import {type ReactNode, useState} from 'react';
import {type BusinessError, type BusinessMessages, splitRefusal, unedited} from '@/shared/api';
import {type CompoDraft, type CompoFormErrors, type CompoFormValues, toCompoFormValues, validateCompoForm} from './compo-form';
import {CompoFormContext, type CompoFormState} from './compo-form-context';

export interface CompoFormProviderProps {
    /** Called only with values that pass the format rules. */
    readonly onSubmit: (draft: CompoDraft) => void;
    readonly initial?: CompoFormValues;
    readonly busy?: boolean;
    /** Why the last submit was refused (docs/error-handling.md). */
    readonly error?: BusinessError | undefined;
    readonly messages?: BusinessMessages;
    readonly children: ReactNode;
}

const FIELDS = ['title', 'type', 'resultsUrl'] as const satisfies readonly (keyof CompoFormValues)[];

/** The values of a compo form being filled in, their format rules and why the last submit was refused. */
export function CompoFormProvider({onSubmit, initial, busy = false, error, messages = {}, children}: CompoFormProviderProps) {
    const [values, setValues] = useState<CompoFormValues>(() => initial ?? toCompoFormValues());
    const [errors, setErrors] = useState<CompoFormErrors>({});
    const [edited, setEdited] = useState<{readonly error: BusinessError | undefined; readonly fields: ReadonlySet<string>}>({error, fields: new Set()});
    if (edited.error !== error) {
        setEdited({error, fields: new Set()});
    }
    const refusal = splitRefusal(error, messages, FIELDS);

    const state: CompoFormState = {
        values,
        errors,
        refusals: unedited(refusal.fields, edited.fields),
        change: (field) => (value) => {
            setValues((current) => ({...current, [field]: value}));
            setErrors((current) => Object.fromEntries(Object.entries(current).filter(([key]) => key !== field)));
            setEdited((current) => (current.fields.has(field) ? current : {...current, fields: new Set([...current.fields, field])}));
        },
        submit: () => {
            const result = validateCompoForm(values);
            if (result.ok) {
                setErrors({});
                onSubmit(result.draft);
            } else {
                setErrors(result.errors);
            }
        },
        busy,
        error: refusal.form,
    };

    return <CompoFormContext value={state}>{children}</CompoFormContext>;
}
