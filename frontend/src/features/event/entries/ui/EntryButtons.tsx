import {useState} from 'react';
import {useTranslation} from 'react-i18next';
import type {CompoEntry} from '@/entities/events';
import {Button} from '@/shared/ui/button';
import {ConfirmDialog} from '@/shared/ui/confirm-dialog';
import {Dialog} from '@/shared/ui/dialog';
import {useEntryForm} from '../model/entry-form-context';
import {EntryFormProvider} from '../model/EntryFormProvider';
import {useRemoveEntry} from '../model/remove-entry-context';
import {RemoveEntryProvider} from '../model/RemoveEntryProvider';
import {EntryFields} from './EntryFields';

export interface EnterWorkButtonProps {
    readonly event: string;
    readonly compo: string;
}

/** Enters a work in the compo: a dialog of the work, its place and its notes. */
export function EnterWorkButton({event, compo}: EnterWorkButtonProps) {
    const {t} = useTranslation();
    // Whether the dialog is open is its own UI state; every opening starts a fresh entry.
    const [open, setOpen] = useState(false);
    const close = () => {
        setOpen(false);
    };
    return (
        <>
            <Button color="secondary" onClick={() => {
                setOpen(true);
            }}>
                {t('events.addEntry')}
            </Button>
            {open && (
                <EntryFormProvider event={event} compo={compo} onSaved={close}>
                    <EntryDialog title={t('events.addEntry')} submitLabel={t('events.add')} withWork onCancel={close}/>
                </EntryFormProvider>
            )}
        </>
    );
}

export interface EntryButtonProps {
    readonly event: string;
    readonly compo: string;
    readonly entry: CompoEntry;
}

/** Corrects the place and the notes of one entry; its work stays. */
export function CorrectEntryButton({event, compo, entry}: EntryButtonProps) {
    const {t} = useTranslation();
    const [open, setOpen] = useState(false);
    const close = () => {
        setOpen(false);
    };
    const title = t('events.editEntry', {title: entry.software.title});
    return (
        <>
            <Button color="secondary" size="sm" ariaLabel={title} onClick={() => {
                setOpen(true);
            }}>
                {t('actions.edit')}
            </Button>
            {open && (
                <EntryFormProvider event={event} compo={compo} entry={entry} onSaved={close}>
                    <EntryDialog title={title} submitLabel={t('actions.save')} withWork={false} onCancel={close}/>
                </EntryFormProvider>
            )}
        </>
    );
}

function EntryDialog({title, submitLabel, withWork, onCancel}: {readonly title: string; readonly submitLabel: string; readonly withWork: boolean; readonly onCancel: () => void}) {
    const {t} = useTranslation();
    const {submit, busy} = useEntryForm();
    return (
        <Dialog
            open
            title={title}
            onClose={busy ? noop : onCancel}
            focusField
            actions={(
                <>
                    <Button color="secondary" disabled={busy} onClick={onCancel}>{t('actions.cancel')}</Button>
                    <Button loading={busy} onClick={submit}>{submitLabel}</Button>
                </>
            )}
        >
            <EntryFields withWork={withWork}/>
        </Dialog>
    );
}

export interface RemoveEntryButtonProps extends EntryButtonProps {
    /** The title of the compo, named in the question. */
    readonly compoTitle: string;
}

/** Removes one entry from the results after asking. */
export function RemoveEntryButton({event, compo, entry, compoTitle}: RemoveEntryButtonProps) {
    return (
        <RemoveEntryProvider event={event} compo={compo} entry={entry.id}>
            <RemoveWithConfirmation title={entry.software.title} compoTitle={compoTitle}/>
        </RemoveEntryProvider>
    );
}

function RemoveWithConfirmation({title, compoTitle}: {readonly title: string; readonly compoTitle: string}) {
    const {t} = useTranslation();
    const {remove, removing, removed, error} = useRemoveEntry();
    // Whether the confirmation is open is the dialog's own UI state, not business state.
    const [asking, setAsking] = useState(false);
    return (
        <>
            <Button color="secondary" size="sm" ariaLabel={t('events.removeEntryOf', {title})} onClick={() => {
                setAsking(true);
            }}>
                {t('actions.remove')}
            </Button>
            <ConfirmDialog
                open={asking && !removed}
                title={t('events.removeEntry')}
                confirmLabel={t('actions.remove')}
                onConfirm={remove}
                onCancel={() => {
                    setAsking(false);
                }}
                busy={removing}
                error={error}
            >
                {t('events.removeEntryQuestion', {title, compo: compoTitle})}
            </ConfirmDialog>
        </>
    );
}

function noop() {
    // Escape does nothing while the entry is being saved.
}
