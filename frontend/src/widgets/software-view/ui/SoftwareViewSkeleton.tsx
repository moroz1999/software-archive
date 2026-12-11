import {CommentThreadSkeleton} from '@/features/comment/thread';
import {EntryHistorySkeleton} from '@/features/journal/entry-history';
import {SoftwareRatingSkeleton, SoftwareVotesSkeleton} from '@/features/software/vote';
import {SoftwareScreenshotsSkeleton} from '@/entities/software';
import {ChipSkeleton} from '@/shared/ui/chip';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';
import {ReleasesBlockSkeleton} from './ReleasesBlockSkeleton';

/** The facts in one line: the platform, the release date and who made it. */
const FACTS = [1, 2, 3] as const;

/** The whole page of software while it loads: its facts with the hardware and the category, its description, then every block most software has. */
export function SoftwareViewSkeleton() {
    return (
        <Stack gap="xl">
            <Stack gap="lg">
                {FACTS.map((fact) => (
                    <Stack key={fact} gap="xs">
                        <TextSkeleton variant="label" width="sm"/>
                        <TextSkeleton/>
                    </Stack>
                ))}
                <Stack gap="xs">
                    <TextSkeleton variant="label" width="sm"/>
                    <TextSkeleton variant="label" width="sm"/>
                    <ChipSkeleton/>
                </Stack>
                <Stack gap="xs">
                    <TextSkeleton variant="label" width="sm"/>
                    <ChipSkeleton/>
                </Stack>
                <Stack gap="sm">
                    <TextSkeleton width="full"/>
                    <TextSkeleton width="lg"/>
                </Stack>
            </Stack>
            <SoftwareRatingSkeleton/>
            <SoftwareScreenshotsSkeleton/>
            <ReleasesBlockSkeleton/>
            <SoftwareVotesSkeleton/>
            <TextSkeleton variant="bodySm" width="lg"/>
            <CommentThreadSkeleton/>
            <EntryHistorySkeleton/>
        </Stack>
    );
}
