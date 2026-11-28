import {type ReactNode, useState} from 'react';
import {useMutation, useQueryClient} from '@tanstack/react-query';
import {useTranslation} from 'react-i18next';
import {COMMENTS_QUERY_KEY} from '@/entities/comments';
import {businessErrorMessage, businessErrorOf} from '@/shared/api';
import {commentMessages} from '../config/messages';
import {CommentFormContext} from './comment-form-context';

/** The bounds of a comment, the same the archive keeps (docs/domain/comments.md). */
const MIN_LENGTH = 2;
const MAX_LENGTH = 5000;

export interface CommentFormProviderProps {
    /** The text the form starts from: the comment's own when it is edited. */
    readonly initialText?: string;
    /** Sends the text to the archive. */
    readonly send: (text: string) => Promise<void>;
    /** The comment was stored; the discussion loads again. */
    readonly onDone: () => void;
    readonly onCancel: () => void;
    readonly children: ReactNode;
}

/** A comment being written; once stored, every discussion goes stale and the shown one loads again. */
export function CommentFormProvider({initialText = '', send, onDone, onCancel, children}: CommentFormProviderProps) {
    const {t} = useTranslation();
    const queryClient = useQueryClient();
    const [text, setText] = useState(initialText);
    const [tried, setTried] = useState(false);
    const {mutate, isPending, error} = useMutation({
        mutationFn: (sent: string) => send(sent),
        onSuccess: async () => {
            await queryClient.invalidateQueries({queryKey: COMMENTS_QUERY_KEY});
            onDone();
        },
    });
    const length = text.trim().length;
    const valid = length >= MIN_LENGTH && length <= MAX_LENGTH;
    const businessError = businessErrorOf(error);

    return (
        <CommentFormContext value={{
            text,
            setText,
            textError: tried && !valid ? t('comments.textRule') : undefined,
            error: businessError === undefined ? undefined : businessErrorMessage(businessError, commentMessages(t)),
            sending: isPending,
            submit: () => {
                setTried(true);
                if (valid) {
                    mutate(text.trim());
                }
            },
            cancel: onCancel,
        }}>
            {children}
        </CommentFormContext>
    );
}
