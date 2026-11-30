import {keepPreviousData, queryOptions} from '@tanstack/react-query';
import {EVENT_QUERY_KEY} from '@/entities/events';
import type {EventCatalogFilter} from '../model/catalog-filter';
import {fetchEventCatalogPage, fetchEventYears} from './catalog-api';

/** A page of the catalog; another filter or page keeps the shown one until its own arrives. */
export function eventCatalogQuery(filter: EventCatalogFilter) {
    return queryOptions({
        queryKey: [...EVENT_QUERY_KEY, 'catalog', filter],
        queryFn: ({signal}) => fetchEventCatalogPage(filter, signal),
        placeholderData: keepPreviousData,
    });
}

/** The years to browse the catalog by. */
export function eventYearsQuery() {
    return queryOptions({queryKey: [...EVENT_QUERY_KEY, 'years'], queryFn: ({signal}) => fetchEventYears(signal)});
}
