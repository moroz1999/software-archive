import {ScreenshotGallerySkeleton} from '@/shared/ui/screenshot-gallery';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';

/** The screenshots while they load: the bone of their heading over the thumbnails. */
export function SoftwareScreenshotsSkeleton() {
    return (
        <div data-testid="software-screenshots-skeleton" aria-hidden="true">
            <Stack gap="md">
                <TextSkeleton variant="title"/>
                <ScreenshotGallerySkeleton/>
            </Stack>
        </div>
    );
}
