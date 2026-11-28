import type {ReactNode} from 'react';
import {useMutation, useQueryClient} from '@tanstack/react-query';
import {useTranslation} from 'react-i18next';
import {COMMENTS_QUERY_KEY} from '@/entities/comments';
import {businessErrorMessage, businessErrorOf} from '@/shared/api';
import {deleteComment} from '../api/comment-api';
import {commentMessages} from '../config/messages';
import {DeleteCommentContext} from './delete-comment-context';

export interface DeleteCommentProviderProps {
    readonly id: string;
    readonly children: ReactNode;
}

/** Deleting a comment with its replies; every discussion goes stale and the shown one loads again. */
export function DeleteCommentProvider({id, children}: DeleteCommentProviderProps) {
    const {t} = useTranslation();
    const queryClient = useQueryClient();
    const {mutate, isPending, error} = useMutation({
        mutationFn: () => deleteComment(id),
        onSuccess: () => queryClient.invalidateQueries({queryKey: COMMENTS_QUERY_KEY}),
    });
    const businessError = businessErrorOf(error);
    return (
        <DeleteCommentContext value={{
            remove: () => {
                mutate();
            },
            deleting: isPending,
            error: businessError === undefined ? undefined : businessErrorMessage(businessError, commentMessages(t)),
        }}>
            {children}
        </DeleteCommentContext>
    );
}
