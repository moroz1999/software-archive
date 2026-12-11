import {CommentThreadSkeleton} from '@/features/comment/thread';
import {EntryHistorySkeleton} from '@/features/journal/entry-history';
import {CreditedReleasesSkeleton, CreditedSoftwareSkeleton} from '@/entities/software';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';

/** The whole page of a group while it loads: the types, labels and places of a group, then every block of the page. */
export function GroupViewSkeleton() {
    return (
        <Stack gap="xl">
            <Stack gap="lg">
                {[1, 2, 3].map((section) => (
                    <Stack key={section} gap="xs">
                        <TextSkeleton variant="label" width="sm"/>
                        <TextSkeleton/>
                    </Stack>
                ))}
            </Stack>
            <CreditedSoftwareSkeleton/>
            <CreditedReleasesSkeleton/>
            <TextSkeleton variant="bodySm" width="lg"/>
            <CommentThreadSkeleton/>
            <EntryHistorySkeleton/>
        </Stack>
    );
}
