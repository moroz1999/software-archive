import type {UseQueryResult} from '@tanstack/react-query';
import type {Comment} from '@/entities/comments';
import {createRequiredContext} from '@/shared/lib/context';
import type {CommentTarget} from './comment-target';

export interface CommentThreadState {
    readonly target: CommentTarget;
    readonly query: UseQueryResult<readonly Comment[]>;
    /** Whether the reader is signed in and so may comment and reply. */
    readonly mayComment: boolean;
}

export const [CommentThreadContext, useCommentThread] = createRequiredContext<CommentThreadState>('CommentThread');
