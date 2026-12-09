import {platformValues, type components} from '@/shared/api';

export type Platform = components['schemas']['PlatformDto'];

/** The code of a platform of the archive. */
export type PlatformCode = components['schemas']['Platform'];

/** The platform of the archive in a raw value from outside (the browser's storage), or null when it is none. */
export function parsePlatformCode(raw: string | null): PlatformCode | null {
    return platformValues.find((code) => code === raw) ?? null;
}
