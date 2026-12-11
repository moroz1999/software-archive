import {api, apiError, type components} from '@/shared/api';
import type {JournaledEntry} from '../model/journaled-entry';

/** Who touched an entry, when and how, the latest first: `GET /api/journal/{type}/{id}`. */
export async function fetchEntryHistory(entry: JournaledEntry, signal: AbortSignal): Promise<readonly components['schemas']['HistoryLineDto'][]> {
    const {data, error, response} = await api.GET('/api/journal/{type}/{id}', {params: {path: {type: entry.type, id: entry.id}}, signal});
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data;
}
