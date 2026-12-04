import type {ReactNode} from 'react';
import {Inline} from '@/shared/ui/inline';
import {Panel} from '@/shared/ui/panel';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';

export interface ReleaseCardSkeletonProps {
    /** What the card holds under the title and the facts of the release, as bones. */
    readonly children?: ReactNode;
}

/** A release as a card while it loads: its title and type over its date and version. */
export function ReleaseCardSkeleton({children}: ReleaseCardSkeletonProps) {
    return (
        <Panel padding="md">
            <Stack gap="sm">
                <Inline gap="sm" justify="between" align="center">
                    <TextSkeleton variant="title"/>
                    <TextSkeleton variant="label" width="xs"/>
                </Inline>
                <TextSkeleton variant="bodySm"/>
                {children}
            </Stack>
        </Panel>
    );
}
