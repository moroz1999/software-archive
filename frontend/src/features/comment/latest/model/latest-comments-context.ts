import type {UseQueryResult} from '@tanstack/react-query';
import {createRequiredContext} from '@/shared/lib/context';
import type {fetchLatestComments} from '../api/latest-comments-api';

export interface LatestCommentsState {
    readonly comments: UseQueryResult<Awaited<ReturnType<typeof fetchLatestComments>>>;
    /** Another page has been loading over the shown comments for a while: the pages are locked. */
    readonly changing: boolean;
}

/** The page of the latest comments the address asks for, for the blocks inside a LatestCommentsProvider. */
export const [LatestCommentsContext, useLatestComments] = createRequiredContext<LatestCommentsState>('LatestComments');
