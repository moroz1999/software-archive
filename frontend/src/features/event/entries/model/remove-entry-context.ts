import {createRequiredContext} from '@/shared/lib/context';

export interface RemoveEntryState {
    readonly remove: () => void;
    readonly removing: boolean;
    readonly removed: boolean;
    /** Why the entry could not be removed. */
    readonly error: string | undefined;
}

/** The removal of one entry, for the controls inside a RemoveEntryProvider. */
export const [RemoveEntryContext, useRemoveEntry] = createRequiredContext<RemoveEntryState>('RemoveEntry');
