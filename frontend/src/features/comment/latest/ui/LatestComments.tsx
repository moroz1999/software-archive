import {useTranslation} from 'react-i18next';
import {CommentPanel, CommentsSkeleton} from '@/entities/comments';
import {authorPath} from '@/entities/authors';
import {groupPath} from '@/entities/groups';
import {labelPath} from '@/entities/labels';
import {releasePath, softwarePath} from '@/entities/software';
import {useSkeleton} from '@/shared/lib/loading';
import {LoadingState} from '@/shared/ui/loading-state';
import {Pagination} from '@/shared/ui/pagination';
import {Stack} from '@/shared/ui/stack';
import {Text, TextLink} from '@/shared/ui/typography';
import type {LatestComment} from '../api/latest-comments-api';
import {commentsHref} from '../config/paths';
import {useLatestComments} from '../model/latest-comments-context';

/** A whole page of the comments (docs/data-loading.md). */
const SKELETON_COMMENTS = 20;

/** The comments of the whole archive, newest first, each leading to itself on the page of what it is about. */
export function LatestComments() {
    const {t} = useTranslation();
    const {comments, changing} = useLatestComments();
    const skeleton = useSkeleton(comments);

    if (skeleton || comments.isPending) {
        return <div data-testid="latest-comments-skeleton"><CommentsSkeleton count={SKELETON_COMMENTS} withAbout/></div>;
    }
    if (comments.isLoadingError) {
        // The error dialog shows why it failed (docs/error-handling.md).
        return null;
    }
    if (comments.data.content.length === 0) {
        return <Text tone="muted">{t('comments.none')}</Text>;
    }
    return (
        <LoadingState loading={changing}>
            <Stack gap="lg">
                <Stack as="ul" gap="lg">
                    {comments.data.content.map((comment) => (
                        <li key={comment.id}>
                            <CommentPanel
                                author={comment.author}
                                postedAt={comment.postedAt}
                                text={comment.text}
                                about={<Text variant="title" as="div"><TextLink href={pathOf(comment)}>{comment.target.title}</TextLink></Text>}
                            />
                        </li>
                    ))}
                </Stack>
                <Pagination page={comments.data.page.number} totalPages={comments.data.page.totalPages} hrefOf={commentsHref} disabled={changing}/>
            </Stack>
        </LoadingState>
    );
}

/** Where the comment is read: on the page of what it is about, at the comment itself. */
function pathOf(comment: LatestComment): string {
    const {target} = comment;
    const page = (() => {
        switch (target.type) {
            case 'software': return softwarePath(target.id);
            case 'release': return target.softwareId === null ? softwarePath(target.id) : releasePath(target.softwareId, target.id);
            case 'author': return authorPath(target.id);
            case 'group': return groupPath(target.id);
            case 'label': return labelPath(target.id);
        }
    })();
    return `${page}#comment-${comment.id}`;
}
