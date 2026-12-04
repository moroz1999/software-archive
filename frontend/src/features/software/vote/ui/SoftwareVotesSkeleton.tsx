import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';

/** The votes on software while they load: the bone of their heading over about as many votes as software has. */
export function SoftwareVotesSkeleton() {
    return (
        <div data-testid="software-votes-skeleton" aria-hidden="true">
            <Stack gap="md">
                <TextSkeleton variant="title"/>
                <Stack gap="sm">
                    <TextSkeleton width="lg"/>
                    <TextSkeleton width="lg"/>
                </Stack>
            </Stack>
        </div>
    );
}
