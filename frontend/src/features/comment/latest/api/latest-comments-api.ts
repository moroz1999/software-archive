import {api, apiError, type components} from '@/shared/api';

/** A comment of the whole archive with the entry it is about. */
export type LatestComment = components['schemas']['LatestCommentDto'];

/** A page of the comments of the archive, newest first: `GET /api/comments`. */
export async function fetchLatestComments(page: number, signal: AbortSignal) {
    const {data, error, response} = await api.GET('/api/comments', {params: {query: {page}}, signal});
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data;
}
