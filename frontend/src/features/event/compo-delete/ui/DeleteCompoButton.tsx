import {useState} from 'react';
import {useTranslation} from 'react-i18next';
import {Button} from '@/shared/ui/button';
import {ConfirmDialog} from '@/shared/ui/confirm-dialog';
import {type DeletedCompo, useDeleteCompo} from '../model/delete-compo-context';
import {DeleteCompoProvider} from '../model/DeleteCompoProvider';

export interface DeleteCompoButtonProps {
    readonly compo: DeletedCompo;
    readonly onDeleted: () => void;
}

/** Deletes a compo after asking; one with entries stays, the dialog says why. */
export function DeleteCompoButton({compo, onDeleted}: DeleteCompoButtonProps) {
    return (
        <DeleteCompoProvider compo={compo} onDeleted={onDeleted}>
            <DeleteWithConfirmation/>
        </DeleteCompoProvider>
    );
}

function DeleteWithConfirmation() {
    const {t} = useTranslation();
    const {compo, remove, deleting, deleted, error} = useDeleteCompo();
    // Whether the confirmation is open is the dialog's own UI state, not business state.
    const [asking, setAsking] = useState(false);
    return (
        <>
            <Button color="danger" onClick={() => {
                setAsking(true);
            }}>
                {t('actions.delete')}
            </Button>
            <ConfirmDialog
                open={asking && !deleted}
                title={t('events.deleteCompo')}
                confirmLabel={t('actions.deleteForGood')}
                onConfirm={remove}
                onCancel={() => {
                    setAsking(false);
                }}
                busy={deleting}
                error={error}
            >
                {t('events.deleteCompoQuestion', {title: compo.title})}
            </ConfirmDialog>
        </>
    );
}
