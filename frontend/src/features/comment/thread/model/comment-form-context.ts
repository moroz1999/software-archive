import {createRequiredContext} from '@/shared/lib/context';

export interface CommentFormState {
    readonly text: string;
    readonly setText: (text: string) => void;
    /** Why the text cannot be sent, once the reader tried to. */
    readonly textError: string | undefined;
    /** Why the archive refused the comment. */
    readonly error: string | undefined;
    readonly sending: boolean;
    /** Sends the text, or tells why it cannot be sent. */
    readonly submit: () => void;
    readonly cancel: () => void;
}

/** A comment being written: a new one, a reply or a change of one, for the form inside a CommentFormProvider. */
export const [CommentFormContext, useCommentForm] = createRequiredContext<CommentFormState>('CommentForm');
