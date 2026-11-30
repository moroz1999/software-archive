import type {QueryClient} from '@tanstack/react-query';
import type {LoaderFunctionArgs} from 'react-router';
import {eventCompoResultsQuery, eventDetailsQuery, requireEventId} from '@/entities/events';
import {preloadView} from '@/shared/api';

/** Route loader: the event and its compos are at the top of the page; a malformed id is a page that does not exist. */
export function preloadEventViewPage(queryClient: QueryClient): (args: LoaderFunctionArgs) => Promise<null> {
    return ({params}) => {
        const id = requireEventId(params['id']);
        return preloadView([queryClient.query(eventDetailsQuery(id)), queryClient.query(eventCompoResultsQuery(id))]);
    };
}
