import type {components} from '@/shared/api';

/** A file of a release archive, a directory with its files inside. */
export type ReleaseFile = components['schemas']['ReleaseFileDto'];


/** Where one file of a release file is downloaded, unpacked from the archives it lies in. */
export function releaseFileContentPath(softwareId: string, releaseId: string, fileId: string): string {
    return `/api/software/${softwareId}/releases/${releaseId}/files/${fileId}/content`;
}
