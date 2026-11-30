import type {QueryClient} from '@tanstack/react-query';
import {countriesQuery} from '@/entities/locations';
import {preloadView} from '@/shared/api';

/** Route loader: the countries to place the event in come with the form. */
export function preloadEventNewPage(queryClient: QueryClient): () => Promise<null> {
    return () => preloadView([queryClient.query(countriesQuery())]);
}
