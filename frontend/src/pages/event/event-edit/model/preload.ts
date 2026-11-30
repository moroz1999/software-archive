import type {QueryClient} from '@tanstack/react-query';
import type {LoaderFunctionArgs} from 'react-router';
import {eventDetailsQuery, requireEventId} from '@/entities/events';
import {countriesQuery} from '@/entities/locations';
import {preloadView} from '@/shared/api';

/** Route loader: the event and the countries of its venues fill the form; a malformed id is a page that does not exist. */
export function preloadEventEditPage(queryClient: QueryClient): (args: LoaderFunctionArgs) => Promise<null> {
    return ({params}) => {
        const id = requireEventId(params['id']);
        return preloadView([queryClient.query(eventDetailsQuery(id)), queryClient.query(countriesQuery())]);
    };
}
