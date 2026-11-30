import type {QueryClient} from '@tanstack/react-query';
import type {LoaderFunctionArgs} from 'react-router';
import {eventDetailsQuery, requireEventId} from '@/entities/events';
import {preloadView} from '@/shared/api';

/** Route loader: the event the compo is added to leads the way back; a malformed id is a page that does not exist. */
export function preloadCompoNewPage(queryClient: QueryClient): (args: LoaderFunctionArgs) => Promise<null> {
    return ({params}) => preloadView([queryClient.query(eventDetailsQuery(requireEventId(params['id'])))]);
}
