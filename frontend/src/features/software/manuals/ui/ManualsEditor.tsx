import {useState} from 'react';
import {useTranslation} from 'react-i18next';
import {type Manual, ManualLink, MANUAL_EXTENSIONS} from '@/entities/software';
import {Button} from '@/shared/ui/button';
import {ConfirmDialog} from '@/shared/ui/confirm-dialog';
import {FileUpload} from '@/shared/ui/file-upload';
import {ChevronDownIcon, ChevronUpIcon} from '@/shared/ui/icon';
import {Inline} from '@/shared/ui/inline';
import {Stack} from '@/shared/ui/stack';
import {Heading, Text} from '@/shared/ui/typography';
import {useEditManuals} from '../model/edit-manuals-context';

/** The manuals inside an EditManualsProvider, to add, delete and reorder. */
export function ManualsEditor() {
    const {t} = useTranslation();
    const {query, upload, busy, error} = useEditManuals();

    return (
        <Stack as="section" gap="md" ariaLabel={t('manuals.heading')}>
            <Heading level={2} variant="title">{t('manuals.heading')}</Heading>
            {query.isSuccess && <ManualList manuals={query.data}/>}
            {error !== undefined && <Text role="alert" tone="danger">{error}</Text>}
            <Stack gap="xs">
                <FileUpload label={t('manuals.add')} accept={MANUAL_EXTENSIONS.join(',')} multiple disabled={busy} onFiles={upload}/>
                <Text variant="bodySm" tone="muted">{t('manuals.hint')}</Text>
            </Stack>
        </Stack>
    );
}

function ManualList({manuals}: {readonly manuals: readonly Manual[]}) {
    const {t} = useTranslation();
    const {move, remove, busy, deleteError, deleted} = useEditManuals();
    // Which deletion is being asked about is the dialog's own UI state, not business state.
    const [asking, setAsking] = useState<Manual | null>(null);

    if (manuals.length === 0) {
        return <Text tone="muted">{t('manuals.none')}</Text>;
    }
    return (
        <>
            <Stack as="ul" gap="sm" ariaLabel={t('manuals.heading')}>
                {manuals.map((manual, index) => {
                    const n = index + 1;
                    return (
                        <Stack as="li" key={manual.id} gap="xs">
                            <Stack gap="none"><ManualLink manual={manual}/></Stack>
                            <Inline gap="xs">
                                <Button color="secondary" square ariaLabel={t('manuals.moveUp', {n})} disabled={busy || index === 0} onClick={() => {
                                    move(manual.id, -1);
                                }}><ChevronUpIcon/></Button>
                                <Button color="secondary" square ariaLabel={t('manuals.moveDown', {n})} disabled={busy || n === manuals.length} onClick={() => {
                                    move(manual.id, 1);
                                }}><ChevronDownIcon/></Button>
                                <Button size="sm" color="danger" ariaLabel={t('manuals.delete', {n})} disabled={busy} onClick={() => {
                                    setAsking(manual);
                                }}>{t('actions.delete')}</Button>
                            </Inline>
                        </Stack>
                    );
                })}
            </Stack>
            <ConfirmDialog
                open={asking !== null && deleted !== asking.id}
                title={t('manuals.deleteTitle')}
                confirmLabel={t('actions.deleteForGood')}
                onConfirm={() => {
                    if (asking !== null) {
                        remove(asking.id);
                    }
                }}
                onCancel={() => {
                    setAsking(null);
                }}
                busy={busy}
                error={deleteError}
            >
                {asking === null ? null : t('manuals.deleteQuestion', {name: asking.fileName})}
            </ConfirmDialog>
        </>
    );
}
