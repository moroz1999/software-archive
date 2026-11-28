import {type ReactNode, useId} from 'react';
import {useTranslation} from 'react-i18next';
import {momentText} from '@/shared/lib/i18n';
import {Inline} from '@/shared/ui/inline';
import {LinkedText} from '@/shared/ui/linked-text';
import {Panel} from '@/shared/ui/panel';
import {Stack} from '@/shared/ui/stack';
import {Text} from '@/shared/ui/typography';

export interface CommentPanelProps {
    readonly author: string;
    readonly postedAt: string;
    readonly text: string;
    /** What the comment is about, above its author, in a list of comments of many entries. */
    readonly about?: ReactNode;
    /** What the reader may do to the comment, under its text. */
    readonly actions?: ReactNode;
    /** Shown in place of the text and the actions while the comment is being edited. */
    readonly editor?: ReactNode;
}

/** One comment: who wrote it and when, and its text with the web addresses as links. */
export function CommentPanel({author, postedAt, text, about, actions, editor}: CommentPanelProps) {
    const {i18n} = useTranslation();
    const authorId = useId();
    return (
        <Panel as="article" radius="lg" padding="lg" labelledBy={authorId}>
            <Stack gap="md">
                {about}
                <Inline gap="sm" align="baseline" wrap>
                    <Text as="span" variant="label" tone="strong" id={authorId}>{author}</Text>
                    <Text as="span" variant="label" tone="muted">{momentText(postedAt, i18n.language)}</Text>
                </Inline>
                {editor ?? (
                    <>
                        <Text as="div"><LinkedText text={text}/></Text>
                        {actions !== undefined && <Inline gap="md" wrap>{actions}</Inline>}
                    </>
                )}
            </Stack>
        </Panel>
    );
}
