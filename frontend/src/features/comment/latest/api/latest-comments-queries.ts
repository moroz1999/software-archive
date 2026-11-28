import {keepPreviousData, queryOptions} from '@tanstack/react-query';
import {COMMENTS_QUERY_KEY} from '@/entities/comments';
import {fetchLatestComments} from './latest-comments-api';

/** A page of the latest comments of the archive, the block of their page. */
export function latestCommentsQuery(page: number) {
    return queryOptions({
        queryKey: [...COMMENTS_QUERY_KEY, 'latest', page],
        queryFn: ({signal}) => fetchLatestComments(page, signal),
        placeholderData: keepPreviousData,
    });
}
