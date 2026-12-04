import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';
import {TreeSkeleton} from '@/shared/ui/tree';

/** About as many files as an archive holds, itself the first. */
const FILES = 3;

/** The files of the archive of a release while they load. */
export function ReleaseFilesSkeleton() {
    return (
        <Stack gap="xs">
            <TextSkeleton variant="label" width="sm"/>
            <TreeSkeleton rows={FILES}/>
        </Stack>
    );
}
