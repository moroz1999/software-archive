import type {QueryClient} from '@tanstack/react-query';
import type {LoaderFunctionArgs, ShouldRevalidateFunctionArgs} from 'react-router';
import {eventCatalogQuery, eventYearsQuery, parseEventCatalogFilter} from '@/features/event/catalog';
import {preloadView} from '@/shared/api';

/** Route loader: the catalog of the address and its years are at the top of the page. */
export function preloadEventsPage(queryClient: QueryClient): (args: LoaderFunctionArgs) => Promise<null> {
    return ({request}) => {
        const filter = parseEventCatalogFilter(new URL(request.url).searchParams);
        return preloadView([queryClient.query(eventCatalogQuery(filter)), queryClient.query(eventYearsQuery())]);
    };
}

/**
 * Another filter or page of the catalog is shown at once, its events loading under a spinner, instead of waiting for
 * the preload window: only entering the page preloads it (docs/data-loading.md).
 */
export function shouldPreloadEventsPage({currentUrl, nextUrl}: ShouldRevalidateFunctionArgs): boolean {
    return currentUrl.pathname !== nextUrl.pathname;
}
