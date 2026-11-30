import type {UseQueryResult} from '@tanstack/react-query';
import {createRequiredContext} from '@/shared/lib/context';
import type {EventCatalogPage, EventYear} from '../api/catalog-api';
import type {EventCatalogFilter} from './catalog-filter';

export interface EventCatalogState {
    /** What the address asks the catalog to show. */
    readonly filter: EventCatalogFilter;
    readonly events: UseQueryResult<EventCatalogPage>;
    readonly years: UseQueryResult<readonly EventYear[]>;
    /** Another filter or page has been loading over the shown events for a while: the controls are locked. */
    readonly changing: boolean;
    /** Goes to the address of another filter. */
    readonly show: (filter: EventCatalogFilter) => void;
}

/** The catalog's filter and queries, for the blocks inside an EventCatalogProvider. */
export const [EventCatalogContext, useEventCatalog] = createRequiredContext<EventCatalogState>('EventCatalog');
