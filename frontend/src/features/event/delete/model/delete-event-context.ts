import {createRequiredContext} from '@/shared/lib/context';

/** The event to delete, under its title. */
export interface DeletedEvent {
    readonly id: string;
    readonly title: string;
}

export interface DeleteEventState {
    readonly event: DeletedEvent;
    readonly remove: () => void;
    readonly deleting: boolean;
    readonly deleted: boolean;
    /** Why the event could not be deleted. */
    readonly error: string | undefined;
}

/** The deletion, for the controls inside a DeleteEventProvider. */
export const [DeleteEventContext, useDeleteEvent] = createRequiredContext<DeleteEventState>('DeleteEvent');
