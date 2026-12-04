import {RatingStarsSkeleton} from '@/shared/ui/rating-stars';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';

/** The rating of software while it loads: bones for its name and its stars. */
export function SoftwareRatingSkeleton() {
    return (
        <div data-testid="software-rating-skeleton" aria-hidden="true">
            <Stack gap="xs">
                <TextSkeleton variant="label" width="sm"/>
                <RatingStarsSkeleton/>
            </Stack>
        </div>
    );
}
