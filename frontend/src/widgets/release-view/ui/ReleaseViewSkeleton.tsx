import {CommentThreadSkeleton} from '@/features/comment/thread';
import {EntryHistorySkeleton} from '@/features/journal/entry-history';
import {SoftwareScreenshotsSkeleton} from '@/entities/software';
import {ButtonSkeleton} from '@/shared/ui/button';
import {ChipSkeleton} from '@/shared/ui/chip';
import {Inline} from '@/shared/ui/inline';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';
import {ReleaseFilesSkeleton} from './ReleaseFilesSkeleton';

/** The facts most releases have: the software, the date, the version and the type. */
const FACTS = [1, 2, 3, 4] as const;

/** The whole page of a release while it loads: its facts and its archive, then its screenshots and its discussion. */
export function ReleaseViewSkeleton() {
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
                    <TextSkeleton/>
                    <TextSkeleton variant="bodySm" width="sm"/>
                    <Inline gap="sm"><ButtonSkeleton/><ButtonSkeleton/></Inline>
                </Stack>
                <ReleaseFilesSkeleton/>
                <Stack gap="xs">
                    <TextSkeleton variant="label" width="sm"/>
                    <TextSkeleton variant="label" width="sm"/>
                    <ChipSkeleton/>
                </Stack>
                <Stack gap="xs">
                    <TextSkeleton variant="label" width="sm"/>
                    <ChipSkeleton/>
                </Stack>
            </Stack>
            <SoftwareScreenshotsSkeleton/>
            <TextSkeleton variant="bodySm" width="lg"/>
            <CommentThreadSkeleton/>
            <EntryHistorySkeleton/>
        </Stack>
    );
}
