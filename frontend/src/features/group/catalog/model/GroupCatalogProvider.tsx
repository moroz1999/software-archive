import {type ReactNode, useMemo} from 'react';
import {useQuery} from '@tanstack/react-query';
import {useNavigate, useSearchParams} from 'react-router';
import {citiesQuery, countriesQuery} from '@/entities/locations';
import {usePlatformSelection} from '@/entities/platforms';
import {useLoadingLock} from '@/shared/lib/loading';
import {groupCatalogQuery} from '../api/catalog-queries';
import {type GroupCatalogFilter, groupCatalogHref, parseGroupCatalogFilter} from './catalog-filter';
import {GroupCatalogContext} from './group-catalog-context';

/**
 * Holds the catalog's filter, read from the address, and its queries for the blocks inside; takes over the calls
 * its route preloaded. A filter is changed by going to its address, so it can be shared and the back button works.
 */
export function GroupCatalogProvider({children}: {readonly children: ReactNode}) {
    const [search] = useSearchParams();
    const navigate = useNavigate();
    const filter = useMemo(() => parseGroupCatalogFilter(search), [search]);
    const {platform} = usePlatformSelection();
    const entries = useQuery(groupCatalogQuery(filter, platform));
    const countries = useQuery(countriesQuery());
    const cities = useQuery(citiesQuery(filter.country));

    const changing = useLoadingLock(entries.isPlaceholderData || entries.isRefetching);
    const state = useMemo(() => ({
        filter,
        entries,
        countries,
        cities,
        changing,
        show: (next: GroupCatalogFilter) => {
            void navigate(groupCatalogHref(next), {preventScrollReset: true});
        },
    }), [filter, changing, entries, countries, cities, navigate]);

    return <GroupCatalogContext value={state}>{children}</GroupCatalogContext>;
}
