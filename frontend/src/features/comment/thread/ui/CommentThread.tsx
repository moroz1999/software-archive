import {useId, useState} from 'react';
import {useTranslation} from 'react-i18next';
import {type Comment, CommentPanel} from '@/entities/comments';
import {useSkeleton} from '@/shared/lib/loading';
import {Button} from '@/shared/ui/button';
import {Inline} from '@/shared/ui/inline';
import {Inset} from '@/shared/ui/inset';
import {Panel} from '@/shared/ui/panel';
import {Stack} from '@/shared/ui/stack';
import {Heading, Text} from '@/shared/ui/typography';
import {editComment, postComment, replyToComment} from '../api/comment-api';
import {useCommentThread} from '../model/comment-thread-context';
import {CommentFormProvider} from '../model/CommentFormProvider';
import {CommentForm} from './CommentForm';
import {CommentThreadSkeleton} from './CommentThreadSkeleton';
import {DeleteCommentButton} from './DeleteCommentButton';

export interface CommentThreadProps {
    /** Tells the provider when the block comes into view. */
    readonly viewportRef?: (element: Element | null) => (() => void) | undefined;
}

/** The discussion of an entry: its comments, the replies under each, and a new comment for a signed-in reader. */
export function CommentThread({viewportRef}: CommentThreadProps) {
    const {t} = useTranslation();
    const {target, query, mayComment} = useCommentThread();
    const skeleton = useSkeleton(query);
    const headingId = useId();
    // Whether the new comment is open is UI state; what is written in it lives in its provider.
    const [adding, setAdding] = useState(false);
    if (skeleton || query.isPending) {
        return <section ref={viewportRef} aria-label={t('comments.title')}><CommentThreadSkeleton/></section>;
    }
    if (query.isLoadingError) {
        // The error dialog shows why it failed (docs/error-handling.md).
        return null;
    }
    const close = () => {
        setAdding(false);
    };
    return (
        <section aria-labelledby={headingId}>
            <Stack gap="lg">
                <Inline gap="md" align="center">
                    <Heading level={2} id={headingId}>{t('comments.title')}</Heading>
                    {mayComment && (
                        <Button size="sm" onClick={() => {
                            setAdding((open) => !open);
                        }}>
                            {t('comments.add')}
                        </Button>
                    )}
                </Inline>
                {adding && (
                    <Panel radius="lg" padding="lg">
                        <CommentFormProvider send={(text) => postComment(target, text)} onDone={close} onCancel={close}>
                            <CommentForm submitLabel={t('comments.post')}/>
                        </CommentFormProvider>
                    </Panel>
                )}
                {query.data.length === 0 ? (
                    <Text tone="muted">{t('comments.none')}</Text>
                ) : (
                    <CommentList comments={query.data}/>
                )}
            </Stack>
        </section>
    );
}

function CommentList({comments}: {readonly comments: readonly Comment[]}) {
    return (
        <Stack as="ul" gap="lg">
            {comments.map((comment) => <ThreadComment key={comment.id} comment={comment}/>)}
        </Stack>
    );
}

type Opened = 'reply' | 'edit' | null;

/** A comment with its actions, the reply being written to it, and its replies under it. */
function ThreadComment({comment}: {readonly comment: Comment}) {
    const {t} = useTranslation();
    const {mayComment} = useCommentThread();
    // Which form of the comment is open is UI state; what is written in it lives in its provider.
    const [opened, setOpened] = useState<Opened>(null);
    const close = () => {
        setOpened(null);
    };
    const toggle = (form: Exclude<Opened, null>) => () => {
        setOpened((open) => (open === form ? null : form));
    };
    return (
        <li id={`comment-${comment.id}`}>
            <Stack gap="lg">
                <CommentPanel
                    author={comment.author}
                    postedAt={comment.postedAt}
                    text={comment.text}
                    actions={(
                        <>
                            {mayComment && <Button size="xs" color="secondary" onClick={toggle('reply')}>{t('comments.reply')}</Button>}
                            {comment.mayEdit && <Button size="xs" color="secondary" onClick={toggle('edit')}>{t('actions.edit')}</Button>}
                            {comment.mayDelete && <DeleteCommentButton id={comment.id}/>}
                        </>
                    )}
                    editor={opened === 'edit' ? (
                        <CommentFormProvider initialText={comment.text} send={(text) => editComment(comment.id, text)} onDone={close} onCancel={close}>
                            <CommentForm submitLabel={t('actions.save')}/>
                        </CommentFormProvider>
                    ) : undefined}
                />
                {opened === 'reply' && (
                    <Inset side="left" padding="xl">
                        <Panel radius="lg" padding="lg">
                            <CommentFormProvider send={(text) => replyToComment(comment.id, text)} onDone={close} onCancel={close}>
                                <CommentForm submitLabel={t('comments.post')}/>
                            </CommentFormProvider>
                        </Panel>
                    </Inset>
                )}
                {comment.replies.length > 0 && (
                    <Inset side="left" padding="xl">
                        <CommentList comments={comment.replies}/>
                    </Inset>
                )}
            </Stack>
        </li>
    );
}
