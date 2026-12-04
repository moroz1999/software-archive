import type {ReactNode} from 'react';
import {Inline} from '@/shared/ui/inline';
import {Inset} from '@/shared/ui/inset';
import {Panel} from '@/shared/ui/panel';
import {RatingStarsSkeleton} from '@/shared/ui/rating-stars';
import {Skeleton, TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';
import styles from './SoftwareCardSkeleton.module.css';

export interface SoftwareCardSkeletonProps {
    /** What the card says more under who made it and the year, as a bone. */
    readonly children?: ReactNode;
}

/** Loading placeholder shaped like SoftwareCardLayout with the stars of voting under it. */
export function SoftwareCardSkeleton({children}: SoftwareCardSkeletonProps) {
    return (
        <Panel
            radius="xl"
            padding="none"
            contentBleed
            footer={<Inset padding="lg" side="inline"><Inset padding="lg" side="bottom"><RatingStarsSkeleton/></Inset></Inset>}
        >
            <Skeleton className={styles.image}/>
            <Inset padding="lg">
                <Stack gap="md">
                    <TextSkeleton variant="title"/>
                    <Inline gap="sm" justify="between" align="baseline">
                        <TextSkeleton variant="label" width="sm"/>
                        <TextSkeleton variant="label" width="xs"/>
                    </Inline>
                    {children}
                </Stack>
            </Inset>
        </Panel>
    );
}
