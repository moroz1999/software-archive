import {createRequiredContext} from '@/shared/lib/context';

export interface DeleteCommentState {
    readonly remove: () => void;
    readonly deleting: boolean;
    /** Why the comment could not be deleted. */
    readonly error: string | undefined;
}

/** The deletion of a comment, for the controls inside a DeleteCommentProvider. */
export const [DeleteCommentContext, useDeleteComment] = createRequiredContext<DeleteCommentState>('DeleteComment');
