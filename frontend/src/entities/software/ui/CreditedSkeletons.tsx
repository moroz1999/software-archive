import {CardGrid} from '@/shared/ui/card-grid';
import {ChipSkeleton} from '@/shared/ui/chip';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';
import {ReleaseCardSkeleton} from './ReleaseCardSkeleton';
import {SoftwareCardSkeleton} from './SoftwareCardSkeleton';

// About as many as a person or a group is credited on (docs/data-loading.md).
const SOFTWARE = [1, 2, 3, 4] as const;
const RELEASES = [1, 2] as const;

/** The software someone is credited on while it loads: the bone of its heading over cards with a line of roles. */
export function CreditedSoftwareSkeleton() {
    return (
        <div data-testid="credited-software-skeleton" aria-hidden="true">
            <Stack gap="md">
                <TextSkeleton variant="title"/>
                <CardGrid>
                    {SOFTWARE.map((card) => <li key={card}><SoftwareCardSkeleton><ChipSkeleton/></SoftwareCardSkeleton></li>)}
                </CardGrid>
            </Stack>
        </div>
    );
}

/** The releases someone is credited on while they load: the bone of their heading over cards with the software and a line of roles. */
export function CreditedReleasesSkeleton() {
    return (
        <div data-testid="credited-releases-skeleton" aria-hidden="true">
            <Stack gap="md">
                <TextSkeleton variant="title"/>
                <CardGrid>
                    {RELEASES.map((card) => (
                        <li key={card}>
                            <ReleaseCardSkeleton>
                                <TextSkeleton variant="bodySm"/>
                                <ChipSkeleton/>
                            </ReleaseCardSkeleton>
                        </li>
                    ))}
                </CardGrid>
            </Stack>
        </div>
    );
}
