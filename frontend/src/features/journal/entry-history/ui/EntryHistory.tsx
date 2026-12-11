import {type Ref, useId} from 'react';
import {useTranslation} from 'react-i18next';
import {dayText} from '@/shared/lib/i18n';
import {useSkeleton} from '@/shared/lib/loading';
import {Stack} from '@/shared/ui/stack';
import {Heading, Text} from '@/shared/ui/typography';
import {useEntryHistory} from '../model/entry-history-context';
import {EntryHistorySkeleton} from './EntryHistorySkeleton';

export interface EntryHistoryProps {
    /** Watched to ask for the history once the block comes into view. */
    readonly viewportRef: Ref<HTMLElement>;
}

/** Who touched the entry, when and how, the latest first; never with what (docs/features/journal.md). */
export function EntryHistory({viewportRef}: EntryHistoryProps) {
    const {t, i18n} = useTranslation();
    const {query} = useEntryHistory();
    const skeleton = useSkeleton(query);
    const headingId = useId();
    if (skeleton || query.isPending) {
        return <section ref={viewportRef} aria-label={t('history.title')}><EntryHistorySkeleton/></section>;
    }
    if (query.isLoadingError) {
        // The error dialog shows why it failed (docs/error-handling.md).
        return null;
    }
    return (
        <section aria-labelledby={headingId}>
            <Stack gap="md">
                <Heading level={2} id={headingId}>{t('history.title')}</Heading>
                {query.data.length === 0 ? (
                    <Text tone="muted">{t('history.none')}</Text>
                ) : (
                    <Stack as="ul" gap="xs" ariaLabel={t('history.title')}>
                        {query.data.map((line, index) => (
                            // Lines have no ids and never change order: the position is the key.
                            <li key={index}>
                                <Text as="span" tone="muted">{dayText(line.at, i18n.language)}</Text>
                                {' '}
                                {line.user !== null && <><Text as="span">{line.user}</Text>{' '}</>}
                                <Text as="span">{t(`history.actions.${line.action}`)}</Text>
                            </li>
                        ))}
                    </Stack>
                )}
            </Stack>
        </section>
    );
}
