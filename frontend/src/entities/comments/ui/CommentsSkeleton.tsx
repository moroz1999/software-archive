import type {ReactNode} from 'react';
import {Inline} from '@/shared/ui/inline';
import {Panel} from '@/shared/ui/panel';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';

export interface CommentsSkeletonProps {
    readonly count: number;
    /** The comments say what each is about, as in a list of comments of many entries. */
    readonly withAbout?: boolean;
    /** What the reader may do to every comment, as bones under its text. */
    readonly actions?: ReactNode;
}

/** Comments while they load, shaped like CommentPanel: who wrote each and when over two lines of text. */
export function CommentsSkeleton({count, withAbout = false, actions}: CommentsSkeletonProps) {
    return (
        <div data-testid="comments-skeleton" aria-hidden="true">
            <Stack as="ul" gap="lg">
                {Array.from({length: count}, (_, index) => (
                    <li key={index}>
                        <Panel radius="lg" padding="lg">
                            <Stack gap="md">
                                {withAbout && <TextSkeleton variant="title"/>}
                                <TextSkeleton variant="label"/>
                                <div>
                                    <TextSkeleton width="full"/>
                                    <TextSkeleton width="lg"/>
                                </div>
                                {actions !== undefined && <Inline gap="md" wrap>{actions}</Inline>}
                            </Stack>
                        </Panel>
                    </li>
                ))}
            </Stack>
        </div>
    );
}
