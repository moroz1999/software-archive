import {api, apiError, type components} from '@/shared/api';
import type {CompoDetails, CompoEntryPage, CompoResults, EventDetails, SoftwareCompoEntries} from '../model/event';
import type {CompoDraft} from '../model/compo-form';
import type {EventDraft} from '../model/event-form';

function toBody(draft: EventDraft): components['schemas']['EventRequestDto'] {
    return {
        title: draft.title,
        kind: draft.kind,
        format: draft.format,
        startDate: draft.startDate,
        endDate: draft.endDate,
        year: draft.year,
        description: draft.description,
        website: draft.website,
        locations: draft.locations.map(({country, city, primary}) => ({country, city, primary})),
    };
}

/** One event: `GET /api/events/{id}`. */
export async function fetchEvent(id: string, signal: AbortSignal): Promise<EventDetails> {
    const {data, error, response} = await api.GET('/api/events/{id}', {params: {path: {id}}, signal});
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data;
}

/** Adds an event and returns its id. */
export async function createEvent(draft: EventDraft): Promise<string> {
    const {data, error, response} = await api.POST('/api/events', {body: toBody(draft)});
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data.id;
}

export async function updateEvent(id: string, draft: EventDraft): Promise<void> {
    const {error, response} = await api.PUT('/api/events/{id}', {params: {path: {id}}, body: toBody(draft)});
    if (error !== undefined) {
        throw apiError(response, error);
    }
}

/** Deletes an event without compos, with its locations. */
export async function deleteEvent(id: string): Promise<void> {
    const {error, response} = await api.DELETE('/api/events/{id}', {params: {path: {id}}});
    if (error !== undefined) {
        throw apiError(response, error);
    }
}

/** Every compo of an event with all its works as cards: `GET /api/events/{id}/results`. */
export async function fetchCompoResults(event: string, signal: AbortSignal): Promise<readonly CompoResults[]> {
    const {data, error, response} = await api.GET('/api/events/{id}/results', {params: {path: {id: event}}, signal});
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data;
}

/** One compo of an event: `GET /api/events/{eventId}/compos/{compoId}`. */
export async function fetchCompo(event: string, compo: string, signal: AbortSignal): Promise<CompoDetails> {
    const {data, error, response} = await api.GET('/api/events/{eventId}/compos/{compoId}', {params: {path: {eventId: event, compoId: compo}}, signal});
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data;
}

/** A page of the results of a compo, counted from 0. */
export async function fetchCompoEntries(event: string, compo: string, page: number, signal: AbortSignal): Promise<CompoEntryPage> {
    const {data, error, response} = await api.GET('/api/events/{eventId}/compos/{compoId}/entries', {
        params: {path: {eventId: event, compoId: compo}, query: {page}},
        signal,
    });
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data;
}

/** Adds a compo to an event and returns its id. */
export async function createCompo(event: string, draft: CompoDraft): Promise<string> {
    const {data, error, response} = await api.POST('/api/events/{eventId}/compos', {params: {path: {eventId: event}}, body: draft});
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data.id;
}

export async function updateCompo(event: string, compo: string, draft: CompoDraft): Promise<void> {
    const {error, response} = await api.PUT('/api/events/{eventId}/compos/{compoId}', {params: {path: {eventId: event, compoId: compo}}, body: draft});
    if (error !== undefined) {
        throw apiError(response, error);
    }
}

/** Deletes a compo without entries. */
export async function deleteCompo(event: string, compo: string): Promise<void> {
    const {error, response} = await api.DELETE('/api/events/{eventId}/compos/{compoId}', {params: {path: {eventId: event, compoId: compo}}});
    if (error !== undefined) {
        throw apiError(response, error);
    }
}

/** A work entered in a compo, with its place when one is recorded. */
export interface EntryDraft {
    readonly software: string;
    readonly place: number | null;
    readonly notes: string | null;
}

/** The place and the notes of one entry; its work stays. */
export interface EntryCorrection {
    readonly place: number | null;
    readonly notes: string | null;
}

export async function enterWork(event: string, compo: string, draft: EntryDraft): Promise<string> {
    const {data, error, response} = await api.POST('/api/events/{eventId}/compos/{compoId}/entries', {
        params: {path: {eventId: event, compoId: compo}},
        body: draft,
    });
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data.id;
}

export async function correctEntry(event: string, compo: string, entry: string, correction: EntryCorrection): Promise<void> {
    const {error, response} = await api.PUT('/api/events/{eventId}/compos/{compoId}/entries/{entryId}', {
        params: {path: {eventId: event, compoId: compo, entryId: entry}},
        body: correction,
    });
    if (error !== undefined) {
        throw apiError(response, error);
    }
}

export async function removeEntry(event: string, compo: string, entry: string): Promise<void> {
    const {error, response} = await api.DELETE('/api/events/{eventId}/compos/{compoId}/entries/{entryId}', {
        params: {path: {eventId: event, compoId: compo, entryId: entry}},
    });
    if (error !== undefined) {
        throw apiError(response, error);
    }
}

/** A work found by its title for an entry, with the name of its platform to tell works of one title apart. */
export type FoundWork = components['schemas']['SoftwareLinkDto.FoundDto'];

/** Finds works by their title, across every platform. */
export async function findWorks(query: string, signal: AbortSignal): Promise<readonly FoundWork[]> {
    const {data, error, response} = await api.GET('/api/software/lookup', {params: {query: {query}}, signal});
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data.items;
}

/** The competition results of a work by event, the newest first: `GET /api/software/{id}/compo-entries`. */
export async function fetchSoftwareCompoEntries(software: string, signal: AbortSignal): Promise<readonly SoftwareCompoEntries[]> {
    const {data, error, response} = await api.GET('/api/software/{id}/compo-entries', {params: {path: {id: software}}, signal});
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data;
}
