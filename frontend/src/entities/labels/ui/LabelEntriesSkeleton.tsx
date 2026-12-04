import {Grid} from '@/shared/ui/grid';
import {TextSkeleton} from '@/shared/ui/skeleton';

/** A whole page of a catalog of names (docs/data-loading.md). */
const ENTRIES = Array.from({length: 100}, (_, index) => index);

/** Loading placeholder shaped like the entries of a catalog of names. */
export function LabelEntriesSkeleton() {
    return (
        <Grid as="ul" desktopColumns={4} tabletColumns={3} mobileColumns={1} gap="md">
            {ENTRIES.map((entry) => <li key={entry}><TextSkeleton/></li>)}
        </Grid>
    );
}
