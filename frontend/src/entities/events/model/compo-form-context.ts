import {createRequiredContext} from '@/shared/lib/context';
import type {CompoFormErrors, CompoFormValues} from './compo-form';

export interface CompoFormState {
    readonly values: CompoFormValues;
    /** Format errors found on the last submit; a field's error clears once the field is edited. */
    readonly errors: CompoFormErrors;
    /** Why the last submit was refused, under the fields the refusal names. */
    readonly refusals: Readonly<Partial<Record<keyof CompoFormValues, string>>>;
    readonly change: (field: keyof CompoFormValues) => (value: string) => void;
    /** Checks the format rules and hands the draft on only when they pass. */
    readonly submit: () => void;
    readonly busy: boolean;
    /** Why the last submit was refused, for what no field takes: shown at the top of the form. */
    readonly error: string | undefined;
}

/** The compo form being filled in, for the fields inside a CompoFormProvider. */
export const [CompoFormContext, useCompoForm] = createRequiredContext<CompoFormState>('CompoForm');
