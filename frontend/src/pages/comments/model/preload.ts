import type {QueryClient} from '@tanstack/react-query';
import type {LoaderFunctionArgs, ShouldRevalidateFunctionArgs} from 'react-router';
import {latestCommentsQuery} from '@/features/comment/latest';
import {preloadView} from '@/shared/api';
import {parsePageParam} from '@/shared/lib/page-param';

/** Route loader: the page of the latest comments the address asks for is the whole view. */
export function preloadCommentsPage(queryClient: QueryClient): (args: LoaderFunctionArgs) => Promise<null> {
    return ({request}) => preloadView([
        queryClient.query(latestCommentsQuery(parsePageParam(new URL(request.url).searchParams.get('page')))),
    ]);
}

/** Another page of comments is shown at once under a spinner: only entering the page preloads it (docs/data-loading.md). */
export function shouldPreloadCommentsPage({currentUrl, nextUrl}: ShouldRevalidateFunctionArgs): boolean {
    return currentUrl.pathname !== nextUrl.pathname;
}
