import type {ReactNode} from 'react';
import {useQuery} from '@tanstack/react-query';
import {useCurrentUser} from '@/entities/users';
import {commentThreadQuery} from '../api/comment-queries';
import type {CommentTarget} from './comment-target';
import {CommentThreadContext} from './comment-thread-context';

export interface CommentThreadProviderProps {
    /** The entry the discussion is about. */
    readonly target: CommentTarget;
    /** The block has come into view: only then is the discussion asked for (docs/data-loading.md). */
    readonly enabled: boolean;
    readonly children: ReactNode;
}

/** The discussion of an entry, asked for once its block comes into view. */
export function CommentThreadProvider({target, enabled, children}: CommentThreadProviderProps) {
    const query = useQuery({...commentThreadQuery(target), enabled});
    const mayComment = useCurrentUser().user !== null;
    return <CommentThreadContext value={{target, query, mayComment}}>{children}</CommentThreadContext>;
}
