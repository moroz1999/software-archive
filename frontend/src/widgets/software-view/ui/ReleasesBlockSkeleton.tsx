import {SoftwareReleasesSkeleton} from '@/entities/software';
import {useAbility} from '@/entities/users';
import {ButtonSkeleton} from '@/shared/ui/button';
import {Inline} from '@/shared/ui/inline';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';

/** The releases while they load: the bone of their heading, with the button of whoever may add one, over the releases. */
export function ReleasesBlockSkeleton() {
    const addsEntries = useAbility('add-entries');
    return (
        <Stack gap="md">
            <Inline gap="sm" justify="between">
                <TextSkeleton variant="title"/>
                {addsEntries && <ButtonSkeleton/>}
            </Inline>
            <SoftwareReleasesSkeleton withActions/>
        </Stack>
    );
}
