import {useState} from 'react';
import {useTranslation} from 'react-i18next';
import {Button} from '@/shared/ui/button';
import {ConfirmDialog} from '@/shared/ui/confirm-dialog';
import {type DeletedEvent, useDeleteEvent} from '../model/delete-event-context';
import {DeleteEventProvider} from '../model/DeleteEventProvider';

export interface DeleteEventButtonProps {
    readonly event: DeletedEvent;
    readonly onDeleted: () => void;
}

/** Deletes an event from the archive after asking; one with compos stays, the dialog says why. */
export function DeleteEventButton({event, onDeleted}: DeleteEventButtonProps) {
    return (
        <DeleteEventProvider event={event} onDeleted={onDeleted}>
            <DeleteWithConfirmation/>
        </DeleteEventProvider>
    );
}

function DeleteWithConfirmation() {
    const {t} = useTranslation();
    const {event, remove, deleting, deleted, error} = useDeleteEvent();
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
                title={t('events.deleteEvent')}
                confirmLabel={t('actions.deleteForGood')}
                onConfirm={remove}
                onCancel={() => {
                    setAsking(false);
                }}
                busy={deleting}
                error={error}
            >
                {t('events.deleteQuestion', {title: event.title})}
            </ConfirmDialog>
        </>
    );
}
