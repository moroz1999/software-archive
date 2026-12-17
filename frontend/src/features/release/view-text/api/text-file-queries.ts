import {queryOptions} from '@tanstack/react-query';
import {fetchReleaseFileContent, SOFTWARE_QUERY_KEY} from '@/entities/software';

/** A file of a release file read as text, as it is: UTF-8, no code page guessed. */
export function releaseTextFileQuery(softwareId: string, releaseId: string, fileId: string) {
    return queryOptions({
        queryKey: [...SOFTWARE_QUERY_KEY, 'release-file-text', softwareId, releaseId, fileId],
        queryFn: async ({signal}) => (await fetchReleaseFileContent(softwareId, releaseId, fileId, signal)).text(),
    });
}
