import {useTranslation} from 'react-i18next';
import {Stack} from '@/shared/ui/stack';
import {Heading} from '@/shared/ui/typography';
import {useManuals} from '../model/manuals-context';
import {ManualLink} from './ManualLink';

/**
 * The manuals inside a ManualsProvider under their heading, each to open or download under its original name; nothing
 * at all while they load or when there are none: most software has none, so they hold no place.
 */
export function SoftwareManuals() {
    const {t} = useTranslation();
    const query = useManuals();

    if (!query.isSuccess || query.data.length === 0) {
        // A failure is shown by the error dialog (docs/error-handling.md).
        return null;
    }
    return (
        <Stack as="section" gap="md" ariaLabel={t('manuals.heading')}>
            <Heading level={2} variant="title">{t('manuals.heading')}</Heading>
            <Stack as="ul" gap="sm">
                {query.data.map((manual) => <Stack as="li" key={manual.id} gap="none"><ManualLink manual={manual}/></Stack>)}
            </Stack>
        </Stack>
    );
}
