import {useId} from 'react';
import {useTranslation} from 'react-i18next';
import {Inline} from '@/shared/ui/inline';
import {Stack} from '@/shared/ui/stack';
import {Heading, Text, TextLink} from '@/shared/ui/typography';
import {compoPath, eventPath} from '../config/paths';
import {eventDatesText} from '../lib/event-dates';
import {useSoftwareCompoEntries} from '../model/details-context';
import {PlaceMark} from './PlaceMark';

export interface SoftwareCompoResultsProps {
    /** Attached while the results are not known yet: they are asked for once it comes near the viewport. */
    readonly viewportRef?: (element: Element | null) => (() => void) | undefined;
}

/**
 * The competition results of a work inside a SoftwareCompoEntriesProvider: each event, the newest first, with the
 * compos the work entered and its place in each. A work that entered no compo shows nothing.
 */
export function SoftwareCompoResults({viewportRef}: SoftwareCompoResultsProps) {
    const {t, i18n} = useTranslation();
    const query = useSoftwareCompoEntries();
    const headingId = useId();
    if (query.isPending) {
        // Most works entered no compo: nothing stands in for a block that is usually empty.
        return <div ref={viewportRef}/>;
    }
    if (query.isLoadingError || query.data.length === 0) {
        return null;
    }
    return (
        <section aria-labelledby={headingId}>
            <Stack gap="md">
                <Heading level={2} variant="title" id={headingId}>{t('events.competitionResults')}</Heading>
                <Stack as="ul" gap="md">
                    {query.data.map(({event, entries}) => {
                        const dates = eventDatesText(event, i18n.language);
                        return (
                            <Stack as="li" key={event.id} gap="xs">
                                <Inline gap="sm" align="baseline" wrap>
                                    <Text as="span"><TextLink href={eventPath(event.id)}>{event.title}</TextLink></Text>
                                    {dates !== null && <Text as="span" variant="bodySm" tone="muted">{dates}</Text>}
                                </Inline>
                                <Stack as="ul" gap="xs">
                                    {entries.map((entry) => (
                                        <li key={entry.id}>
                                            <Inline gap="sm" align="center" wrap>
                                                <Text as="span"><TextLink href={compoPath(event.id, entry.compo.id)}>{entry.compo.title}</TextLink></Text>
                                                {entry.place === null
                                                    ? <Text as="span" variant="bodySm" tone="muted">{t('events.noPlace')}</Text>
                                                    : <PlaceMark place={entry.place}/>}
                                                {entry.notes !== null && <Text as="span" variant="bodySm" tone="muted">{entry.notes}</Text>}
                                            </Inline>
                                        </li>
                                    ))}
                                </Stack>
                            </Stack>
                        );
                    })}
                </Stack>
            </Stack>
        </section>
    );
}
