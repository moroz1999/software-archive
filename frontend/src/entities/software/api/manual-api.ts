import {api, apiError, multipartForm} from '@/shared/api';
import type {Manual} from '../model/manual';

/** The manuals of the software, in their order. */
export async function fetchManuals(softwareId: string, signal: AbortSignal): Promise<readonly Manual[]> {
    const {data, error, response} = await api.GET('/api/software/{softwareId}/manuals', {params: {path: {softwareId}}, signal});
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data;
}

/** Uploads the files as manuals after those there are and returns the new ones. */
export async function uploadManuals(softwareId: string, files: readonly File[]): Promise<readonly Manual[]> {
    const {data, error, response} = await api.POST('/api/software/{softwareId}/manuals', {params: {path: {softwareId}}, body: {files}, bodySerializer: multipartForm});
    if (error !== undefined) {
        throw apiError(response, error);
    }
    return data;
}

export async function deleteManual(softwareId: string, manualId: string): Promise<void> {
    const {error, response} = await api.DELETE('/api/software/{softwareId}/manuals/{manualId}', {params: {path: {softwareId, manualId}}});
    if (error !== undefined) {
        throw apiError(response, error);
    }
}

/** Puts every manual in the order given. */
export async function reorderManuals(softwareId: string, order: readonly string[]): Promise<void> {
    const {error, response} = await api.PUT('/api/software/{softwareId}/manuals/order', {params: {path: {softwareId}}, body: {order}});
    if (error !== undefined) {
        throw apiError(response, error);
    }
}
