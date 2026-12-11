import type {QueryClient} from '@tanstack/react-query';
import type {LoaderFunctionArgs, ShouldRevalidateFunctionArgs} from 'react-router';
import {journalQuery, parseJournalFilter} from '@/features/journal/journal-list';
import {preloadView} from '@/shared/api';

/** Route loader: the actions of the search in the address are at the top of the page. */
export function preloadManagementJournalPage(queryClient: QueryClient): (args: LoaderFunctionArgs) => Promise<null> {
    return ({request}) => preloadView([queryClient.query(journalQuery(parseJournalFilter(new URL(request.url).searchParams)))]);
}

/**
 * Another search or page of the journal is shown at once, its actions loading under a spinner, instead of waiting
 * for the preload window: only entering the page preloads it (docs/data-loading.md).
 */
export function shouldPreloadManagementJournalPage({currentUrl, nextUrl}: ShouldRevalidateFunctionArgs): boolean {
    return currentUrl.pathname !== nextUrl.pathname;
}
