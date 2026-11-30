import {createRequiredContext} from '@/shared/lib/context';

/** The compo to delete, under its event and its title. */
export interface DeletedCompo {
    readonly event: string;
    readonly id: string;
    readonly title: string;
}

export interface DeleteCompoState {
    readonly compo: DeletedCompo;
    readonly remove: () => void;
    readonly deleting: boolean;
    readonly deleted: boolean;
    /** Why the compo could not be deleted. */
    readonly error: string | undefined;
}

/** The deletion, for the controls inside a DeleteCompoProvider. */
export const [DeleteCompoContext, useDeleteCompo] = createRequiredContext<DeleteCompoState>('DeleteCompo');
