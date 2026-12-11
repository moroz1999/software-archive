import {CommentThreadSkeleton} from '@/features/comment/thread';
import {EntryHistorySkeleton} from '@/features/journal/entry-history';
import {CreditedReleasesSkeleton, CreditedSoftwareSkeleton} from '@/entities/software';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';

/** The whole page of a label while it loads: whose the label is, then every block of the page. */
export function LabelViewSkeleton() {
    return (
        <Stack gap="xl">
            <Stack gap="xs">
                <TextSkeleton variant="label" width="sm"/>
                <TextSkeleton/>
            </Stack>
            <CreditedSoftwareSkeleton/>
            <CreditedReleasesSkeleton/>
            <TextSkeleton variant="bodySm" width="lg"/>
            <CommentThreadSkeleton/>
            <EntryHistorySkeleton/>
        </Stack>
    );
}
