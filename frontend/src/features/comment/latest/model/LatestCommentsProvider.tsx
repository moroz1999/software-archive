import type {ReactNode} from 'react';
import {useQuery} from '@tanstack/react-query';
import {useSearchParams} from 'react-router';
import {useLoadingLock} from '@/shared/lib/loading';
import {parsePageParam} from '@/shared/lib/page-param';
import {latestCommentsQuery} from '../api/latest-comments-queries';
import {LatestCommentsContext} from './latest-comments-context';

/** The page of the latest comments of the address; takes over the call its route preloaded. */
export function LatestCommentsProvider({children}: {readonly children: ReactNode}) {
    const [search] = useSearchParams();
    const comments = useQuery(latestCommentsQuery(parsePageParam(search.get('page'))));
    const changing = useLoadingLock(comments.isPlaceholderData || comments.isRefetching);
    return <LatestCommentsContext value={{comments, changing}}>{children}</LatestCommentsContext>;
}
