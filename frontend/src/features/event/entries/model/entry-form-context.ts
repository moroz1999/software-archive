import {createRequiredContext} from '@/shared/lib/context';
import type {EntryFormErrors, EntryFormValues, WorkOption} from './entry-form';

export interface EntryFormState {
    readonly values: EntryFormValues;
    /** Format errors found on the last submit; a field's error clears once the field is edited. */
    readonly errors: EntryFormErrors;
    /** Why the last submit was refused, under the field it names: the work, the place or the notes. */
    readonly refusals: Readonly<Partial<Record<'work' | 'place' | 'notes', string>>>;
    readonly chooseWork: (work: WorkOption | null) => void;
    readonly change: (field: 'place' | 'notes') => (value: string) => void;
    readonly submit: () => void;
    readonly busy: boolean;
    /** Why the last submit was refused, for what no field takes. */
    readonly error: string | undefined;
}

/** The entry being added or corrected, for the fields of its dialog. */
export const [EntryFormContext, useEntryForm] = createRequiredContext<EntryFormState>('EntryForm');
