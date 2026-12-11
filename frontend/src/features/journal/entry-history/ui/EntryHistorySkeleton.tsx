import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';

/** A history while it loads: the bone of its heading over one line. */
export function EntryHistorySkeleton() {
    return (
        <div data-testid="entry-history-skeleton" aria-hidden="true">
            <Stack gap="md">
                <TextSkeleton variant="headline"/>
                <TextSkeleton width="lg"/>
            </Stack>
        </div>
    );
}
