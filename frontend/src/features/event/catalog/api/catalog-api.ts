import {api, apiError, type components} from '@/shared/api';
import type {EventCatalogFilter} from '../model/catalog-filter';

/** A page of the event catalog as the archive gives it. */
export type EventCatalogPage = components['schemas']['PagedModelEventCatalogItemDto'];
/** A year of the catalog with the number of its events. */
export type EventYear = components['schemas']['EventYearDto'];

/** A page of the catalog: `GET /api/events`, with the filters that are set. Events have no platform. */
export async function fetchEventCatalogPage(filter: EventCatalogFilter, signal: AbortSignal): Promise<EventCatalogPage> {
    const {data, error, response} = await api.GET('/api/events', {
        params: {
            query: {
                page: filter.page,
                year: filter.year,
                ...(filter.kind === null ? {} : {kind: filter.kind}),
                ...(filter.byTitle ? {order: 'title' as const} : {}),
            },
        },
        signal,
    });
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data;
}

/** The years that have events, the latest first: `GET /api/events/years`. */
export async function fetchEventYears(signal: AbortSignal): Promise<readonly EventYear[]> {
    const {data, error, response} = await api.GET('/api/events/years', {signal});
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data;
}
