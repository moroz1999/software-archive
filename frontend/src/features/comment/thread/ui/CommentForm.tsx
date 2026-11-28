import {useTranslation} from 'react-i18next';
import {Button} from '@/shared/ui/button';
import {Form, FormActions, FormField, FormMessage} from '@/shared/ui/form';
import {Textarea} from '@/shared/ui/textarea';
import {useCommentForm} from '../model/comment-form-context';

export interface CommentFormProps {
    /** What sending is called: posting a new comment or saving a changed one. */
    readonly submitLabel: string;
}

/** The text of a comment with its buttons; a refusal of the archive at the top. */
export function CommentForm({submitLabel}: CommentFormProps) {
    const {t} = useTranslation();
    const {text, setText, textError, error, sending, submit, cancel} = useCommentForm();
    return (
        <Form onSubmit={submit}>
            {error !== undefined && <FormMessage>{error}</FormMessage>}
            <FormField label={t('comments.text')} error={textError}>
                {(control) => <Textarea {...control} value={text} onChange={setText}/>}
            </FormField>
            <FormActions align="start">
                <Button size="sm" color="secondary" onClick={cancel} disabled={sending}>{t('actions.cancel')}</Button>
                <Button size="sm" type="submit" loading={sending}>{submitLabel}</Button>
            </FormActions>
        </Form>
    );
}
