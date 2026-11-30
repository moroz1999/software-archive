import {type ReactNode, useMemo} from 'react';
import {useQuery} from '@tanstack/react-query';
import {useNavigate, useSearchParams} from 'react-router';
import {useLoadingLock} from '@/shared/lib/loading';
import {eventCatalogQuery, eventYearsQuery} from '../api/catalog-queries';
import {type EventCatalogFilter, eventCatalogHref, parseEventCatalogFilter} from './catalog-filter';
import {EventCatalogContext} from './event-catalog-context';

/**
 * Holds the catalog's filter, read from the address, and its queries for the blocks inside; takes over the calls its
 * route preloaded. A filter is changed by going to its address, so it can be shared and the back button works.
 */
export function EventCatalogProvider({children}: {readonly children: ReactNode}) {
    const [search] = useSearchParams();
    const navigate = useNavigate();
    const filter = useMemo(() => parseEventCatalogFilter(search), [search]);
    const events = useQuery(eventCatalogQuery(filter));
    const years = useQuery(eventYearsQuery());
    const changing = useLoadingLock(events.isPlaceholderData || events.isRefetching);

    const state = useMemo(() => ({
        filter,
        events,
        years,
        changing,
        show: (next: EventCatalogFilter) => {
            void navigate(eventCatalogHref(next), {preventScrollReset: true});
        },
    }), [filter, events, years, changing, navigate]);

    return <EventCatalogContext value={state}>{children}</EventCatalogContext>;
}
