import {CommentsSkeleton} from '@/entities/comments';
import {useCurrentUser} from '@/entities/users';
import {ButtonSkeleton} from '@/shared/ui/button';
import {Inline} from '@/shared/ui/inline';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';

/** A discussion while it loads: the bone of its heading over one comment, with the buttons of a signed-in reader. */
export function CommentThreadSkeleton() {
    const signedIn = useCurrentUser().user !== null;
    return (
        <Stack gap="lg">
            <Inline gap="md" align="center">
                <TextSkeleton variant="headline"/>
                {signedIn && <ButtonSkeleton size="sm"/>}
            </Inline>
            <CommentsSkeleton count={1} actions={signedIn && <ButtonSkeleton size="xs"/>}/>
        </Stack>
    );
}
