import type {Comment} from '@/entities/comments';
import {api, apiError} from '@/shared/api';
import type {CommentTarget} from '../model/comment-target';

/** The discussion of an entry as a tree: `GET /api/{entries}/{id}/comments`. */
export async function fetchCommentThread(target: CommentTarget, signal: AbortSignal): Promise<readonly Comment[]> {
    const params = {params: {path: {id: target.id}}, signal};
    const {data, error, response} = await (() => {
        switch (target.type) {
            case 'software': return api.GET('/api/software/{id}/comments', params);
            case 'release': return api.GET('/api/releases/{id}/comments', params);
            case 'author': return api.GET('/api/authors/{id}/comments', params);
            case 'group': return api.GET('/api/groups/{id}/comments', params);
            case 'label': return api.GET('/api/labels/{id}/comments', params);
        }
    })();
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data;
}

/** Comments an entry. */
export async function postComment(target: CommentTarget, text: string): Promise<void> {
    const request = {params: {path: {id: target.id}}, body: {text}};
    const {error, response} = await (() => {
        switch (target.type) {
            case 'software': return api.POST('/api/software/{id}/comments', request);
            case 'release': return api.POST('/api/releases/{id}/comments', request);
            case 'author': return api.POST('/api/authors/{id}/comments', request);
            case 'group': return api.POST('/api/groups/{id}/comments', request);
            case 'label': return api.POST('/api/labels/{id}/comments', request);
        }
    })();
    if (error !== undefined) {
        throw apiError(response, error);
    }
}

/** Replies to a comment. */
export async function replyToComment(id: string, text: string): Promise<void> {
    const {error, response} = await api.POST('/api/comments/{id}/replies', {params: {path: {id}}, body: {text}});
    if (error !== undefined) {
        throw apiError(response, error);
    }
}

/** Changes the text of a comment. */
export async function editComment(id: string, text: string): Promise<void> {
    const {error, response} = await api.PUT('/api/comments/{id}', {params: {path: {id}}, body: {text}});
    if (error !== undefined) {
        throw apiError(response, error);
    }
}

/** Deletes a comment with its replies. */
export async function deleteComment(id: string): Promise<void> {
    const {error, response} = await api.DELETE('/api/comments/{id}', {params: {path: {id}}});
    if (error !== undefined) {
        throw apiError(response, error);
    }
}
