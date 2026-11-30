import type {QueryClient} from '@tanstack/react-query';
import type {LoaderFunctionArgs, ShouldRevalidateFunctionArgs} from 'react-router';
import {compoDetailsQuery, compoEntriesQuery, requireCompoId, requireEventId} from '@/entities/events';
import {preloadView} from '@/shared/api';
import {parsePageParam} from '@/shared/lib/page-param';

/** Route loader: the compo fills the form, its entries of the page of the address are under it; a malformed id is a page that does not exist. */
export function preloadCompoEditPage(queryClient: QueryClient): (args: LoaderFunctionArgs) => Promise<null> {
    return ({params, request}) => {
        const event = requireEventId(params['id']);
        const compo = requireCompoId(params['compoId']);
        const page = parsePageParam(new URL(request.url).searchParams.get('page'));
        return preloadView([queryClient.query(compoDetailsQuery(event, compo)), queryClient.query(compoEntriesQuery(event, compo, page))]);
    };
}

/** Another page of the entries loads under a spinner: only entering the editing preloads it (docs/data-loading.md). */
export function shouldPreloadCompoEditPage({currentUrl, nextUrl}: ShouldRevalidateFunctionArgs): boolean {
    return currentUrl.pathname !== nextUrl.pathname;
}
