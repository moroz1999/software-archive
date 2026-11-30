import {createRequiredContext} from '@/shared/lib/context';
import type {LocationValue} from '@/shared/lib/form-rules';
import type {EventFormErrors, EventFormValues} from './event-form';

/** The texts of a refusal under the fields it names. */
export type EventFormRefusals = Readonly<Partial<Record<keyof EventFormValues, string>>>;

export interface EventFormState {
    readonly values: EventFormValues;
    /** Format errors found on the last submit; a field's error clears once the field is edited. */
    readonly errors: EventFormErrors;
    /** Why the last submit was refused, under the fields the refusal names; a field's text clears once it is edited. */
    readonly refusals: EventFormRefusals;
    readonly change: (field: Exclude<keyof EventFormValues, 'locations'>) => (value: string) => void;
    readonly changeLocations: (locations: readonly LocationValue[]) => void;
    /** Checks the format rules and hands the draft on only when they pass, asking first before venues are dropped. */
    readonly submit: () => void;
    /** How many saved venues an online event would lose: the editor is asked before; null while nothing is asked. */
    readonly venuesToRemove: number | null;
    readonly confirmVenues: () => void;
    readonly keepVenues: () => void;
    /** Saving runs: the form is locked. */
    readonly busy: boolean;
    /** Why the last submit was refused, for what no field takes: shown at the top of the form. */
    readonly error: string | undefined;
}

/** The event form being filled in, for the fields inside an EventFormProvider. */
export const [EventFormContext, useEventForm] = createRequiredContext<EventFormState>('EventForm');
