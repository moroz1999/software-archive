import type {EntryCorrection, FoundWork} from '@/entities/events';

/** A work found for an entry, shown with its platform: works of one title differ by it. */
export interface WorkOption extends FoundWork {
    readonly type: 'software';
}

/** What an entry dialog holds while it is being filled; an empty text is not known. */
export interface EntryFormValues {
    /** The work entered; chosen once, when the entry is added. */
    readonly work: WorkOption | null;
    readonly place: string;
    readonly notes: string;
}

export interface EntryFormErrors {
    readonly work?: 'required';
    readonly place?: 'invalid';
}

/** Checks the place: empty for none, else a whole number of 1 or more. */
export function placeOf(raw: string): number | null | 'invalid' {
    const text = raw.trim();
    if (text === '') {
        return null;
    }
    return /^\d+$/u.test(text) && Number(text) >= 1 ? Number(text) : 'invalid';
}

/** Checks the format rules of an entry (docs/domain/events.md); the work is checked only while one is to be chosen. */
export function validateEntry(values: EntryFormValues, needsWork: boolean):
    | {readonly ok: true; readonly correction: EntryCorrection}
    | {readonly ok: false; readonly errors: EntryFormErrors} {
    const place = placeOf(values.place);
    const workMissing = needsWork && values.work === null;
    if (place === 'invalid' || workMissing) {
        return {ok: false, errors: {...(workMissing ? {work: 'required'} : {}), ...(place === 'invalid' ? {place: 'invalid'} : {})}};
    }
    return {ok: true, correction: {place, notes: values.notes.trim() === '' ? null : values.notes.trim()}};
}
