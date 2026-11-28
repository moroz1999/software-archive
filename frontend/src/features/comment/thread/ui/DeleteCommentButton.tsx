import {useState} from 'react';
import {useTranslation} from 'react-i18next';
import {Button} from '@/shared/ui/button';
import {ConfirmDialog} from '@/shared/ui/confirm-dialog';
import {useDeleteComment} from '../model/delete-comment-context';
import {DeleteCommentProvider} from '../model/DeleteCommentProvider';

/** Deletes a comment with its replies after asking. */
export function DeleteCommentButton({id}: {readonly id: string}) {
    return <DeleteCommentProvider id={id}><DeleteWithConfirmation/></DeleteCommentProvider>;
}

function DeleteWithConfirmation() {
    const {t} = useTranslation();
    const {remove, deleting, error} = useDeleteComment();
    // Whether the question is open is the dialog's own UI state, not business state.
    const [asking, setAsking] = useState(false);
    return (
        <>
            <Button size="xs" color="danger" onClick={() => {
                setAsking(true);
            }}>
                {t('actions.delete')}
            </Button>
            <ConfirmDialog
                open={asking}
                title={t('comments.delete')}
                confirmLabel={t('actions.deleteForGood')}
                onConfirm={remove}
                onCancel={() => {
                    setAsking(false);
                }}
                busy={deleting}
                error={error}
            >
                {t('comments.deleteQuestion')}
            </ConfirmDialog>
        </>
    );
}
