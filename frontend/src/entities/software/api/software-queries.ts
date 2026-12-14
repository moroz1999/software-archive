import {type QueryClient, queryOptions} from '@tanstack/react-query';
import type {components} from '@/shared/api';
import type {CreditedOwner} from '../model/credited-software';
import {fetchCreditedReleases, fetchCreditedSoftware} from './credited-software-api';
import {fetchCompilationPrograms} from './fetch-software-page';
import {fetchScreenshots} from './screenshot-api';
import {fetchManuals} from './manual-api';
import type {Gallery} from '../model/screenshot';
import {fetchPlatformHardware, fetchReleaseFiles, fetchSoftwareRelease} from './release-api';
import {fetchSoftware, fetchSoftwareReleases} from './software-api';

/** The common prefix of every software query: invalidating it refreshes all of them after a change. */
export const SOFTWARE_QUERY_KEY = ['software'] as const;

/** One software with its details, the block at the top of its page and of its editing. */
export function softwareDetailsQuery(id: string) {
    return queryOptions({
        queryKey: [...SOFTWARE_QUERY_KEY, 'details', id],
        queryFn: ({signal}) => fetchSoftware(id, signal),
    });
}

/** The releases of one software, a block lower on its page. */
export function softwareReleasesQuery(id: string) {
    return queryOptions({
        queryKey: [...SOFTWARE_QUERY_KEY, 'releases', id],
        queryFn: ({signal}) => fetchSoftwareReleases(id, signal),
    });
}

export function compilationProgramsQuery(id: string) {
    return queryOptions({
        queryKey: [...SOFTWARE_QUERY_KEY, 'compilation-items', id],
        queryFn: ({signal}) => fetchCompilationPrograms(id, signal),
    });
}

/** The software a person or a group is credited on, a block lower on their page. */
export function creditedSoftwareQuery(owner: CreditedOwner) {
    return queryOptions({
        queryKey: [...SOFTWARE_QUERY_KEY, 'credited', owner.kind, owner.id],
        queryFn: ({signal}) => fetchCreditedSoftware(owner, signal),
    });
}

/** The releases a person, a group or a label is credited on, a block low on their page. */
export function creditedReleasesQuery(owner: CreditedOwner) {
    return queryOptions({
        queryKey: [...SOFTWARE_QUERY_KEY, 'credited-releases', owner.kind, owner.id],
        queryFn: ({signal}) => fetchCreditedReleases(owner, signal),
    });
}

/** One release of the software as it states itself, the block of its editing. */
export function softwareReleaseQuery(softwareId: string, releaseId: string) {
    return queryOptions({
        queryKey: [...SOFTWARE_QUERY_KEY, 'release', softwareId, releaseId],
        queryFn: ({signal}) => fetchSoftwareRelease(softwareId, releaseId, signal),
    });
}

/** The parsed file tree of one release. */
export function releaseFilesQuery(softwareId: string, releaseId: string) {
    return queryOptions({
        queryKey: [...SOFTWARE_QUERY_KEY, 'release-files', softwareId, releaseId],
        queryFn: ({signal}) => fetchReleaseFiles(softwareId, releaseId, signal),
    });
}

/** The pictures of a gallery of the software itself, or the screenshots of its release when one is given: a block of their pages. */
export function screenshotsQuery(softwareId: string, releaseId: string | null, gallery: Gallery = 'screenshots') {
    return queryOptions({
        queryKey: [...SOFTWARE_QUERY_KEY, 'screenshots', softwareId, releaseId, gallery],
        queryFn: ({signal}) => fetchScreenshots(softwareId, releaseId, signal, gallery),
    });
}

/** The manuals of software, in their order. */
export function manualsQuery(softwareId: string) {
    return queryOptions({
        queryKey: [...SOFTWARE_QUERY_KEY, 'manuals', softwareId],
        queryFn: ({signal}) => fetchManuals(softwareId, signal),
    });
}

/** The hardware of a platform, to choose the hardware of a release from. */
export function platformHardwareQuery(platform: components['schemas']['Platform']) {
    return queryOptions({
        queryKey: ['hardware', platform],
        queryFn: ({signal}) => fetchPlatformHardware(platform, signal),
    });
}

/** Loads the software and then the hardware of its platform: what the forms of software and of its releases need. */
export function querySoftwareWithHardware(queryClient: QueryClient, id: string): Promise<unknown> {
    return queryClient.query(softwareDetailsQuery(id)).then((software) => queryClient.query(platformHardwareQuery(software.platform.code)));
}
