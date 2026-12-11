import {CommentThreadSkeleton} from '@/features/comment/thread';
import {EntryHistorySkeleton} from '@/features/journal/entry-history';
import {CreditedReleasesSkeleton, CreditedSoftwareSkeleton} from '@/entities/software';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';

/** The whole page of an author while it loads: the labels, places and groups of a person, then every block of the page. */
export function AuthorViewSkeleton() {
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
