import type {components} from '@/shared/api';

/** An entry whose changes the journal keeps. */
export interface JournaledEntry {
    readonly type: components['schemas']['JournalEntryType'];
    readonly id: string;
}
