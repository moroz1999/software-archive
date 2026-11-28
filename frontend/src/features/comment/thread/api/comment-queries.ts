import {queryOptions} from '@tanstack/react-query';
import {COMMENTS_QUERY_KEY} from '@/entities/comments';
import type {CommentTarget} from '../model/comment-target';
import {fetchCommentThread} from './comment-api';

/** The discussion of an entry, a block at the bottom of its page. */
export function commentThreadQuery(target: CommentTarget) {
    return queryOptions({
        queryKey: [...COMMENTS_QUERY_KEY, target.type, target.id],
        queryFn: ({signal}) => fetchCommentThread(target, signal),
    });
}
