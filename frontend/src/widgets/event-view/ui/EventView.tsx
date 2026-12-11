import {type ReactNode, useEffect, useId} from 'react';
import {useInViewport} from '@/shared/lib/screen';
import {EntryHistory, EntryHistoryProvider, type JournaledEntry} from '@/features/journal/entry-history';
import {useTranslation} from 'react-i18next';
import {useLocation} from 'react-router';
import {
    compoAnchor, compoEditPath, compoNewPath, type CompoResults, type EventDetails, EventCompoResultsProvider, EventDetailsProvider, eventDatesText,
    eventEditPath, EventHeaderSkeleton, EVENTS_PATH, PlaceMark, useEventCompoResults, useEventDetails,
} from '@/entities/events';
import {locationText, primaryFirst} from '@/entities/locations';
import {SoftwareCardSkeleton, softwarePath} from '@/entities/software';
import {SoftwareCard} from '@/features/software/vote';
import {useSkeleton} from '@/shared/lib/loading';
import {Button} from '@/shared/ui/button';
import {CardGrid} from '@/shared/ui/card-grid';
import {Inline} from '@/shared/ui/inline';
import {PageLayout} from '@/shared/ui/page-layout';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';
import {Heading, Text, TextLink} from '@/shared/ui/typography';

export interface EventViewProps {
    readonly id: string;
}

/** The page of one event: its header, then every compo under its official title with its works as cards. */
export function EventView({id}: EventViewProps) {
    return (
        <EventDetailsProvider key={id} id={id}>
            <LoadedView id={id}/>
        </EventDetailsProvider>
    );
}

function LoadedView({id}: EventViewProps) {
    const {t} = useTranslation();
    const query = useEventDetails();
    const skeleton = useSkeleton(query);

    if (skeleton || query.isPending) {
        return (
            <PageLayout title={<TextSkeleton variant="inherit" width="lg"/>} breadcrumbs="loading">
                <div data-testid="event-view-skeleton" aria-hidden="true">
                    <Stack gap="xl">
                        <EventHeaderSkeleton/>
                        <ComposSkeleton/>
                    </Stack>
                </div>
            </PageLayout>
        );
    }
    if (query.isLoadingError) {
        // The error dialog shows why it failed (docs/error-handling.md).
        return null;
    }
    const event = query.data;
    return (
        <PageLayout
            title={event.title}
            breadcrumbs={[{label: t('pages.events'), href: EVENTS_PATH}, {label: event.title}]}
            actions={event.canChange && (
                <Inline gap="sm" wrap>
                    <Button href={eventEditPath(id)} color="secondary">{t('events.editEvent')}</Button>
                    <Button href={compoNewPath(id)}>{t('events.addCompo')}</Button>
                </Inline>
            )}
        >
            <Stack gap="xl">
                <Header event={event}/>
                <EventCompoResultsProvider event={id}><Compos event={id} canChange={event.canChange}/></EventCompoResultsProvider>
                <History entry={{type: 'event', id}}/>
            </Stack>
        </PageLayout>
    );
}

function Header({event}: {readonly event: EventDetails}) {
    const {t, i18n} = useTranslation();
    const dates = eventDatesText(event, i18n.language) ?? t('events.dateUnknown');
    const places = event.format === 'online'
        ? t('events.formats.online')
        : event.locations.length === 0 ? null : primaryFirst(event.locations).map(locationText).join('; ');
    const description = event.description?.split('\n').filter((line) => line.trim() !== '') ?? [];
    return (
        <Stack gap="lg">
            <Section label={t('events.kind')}><Text>{t(`events.kinds.${event.kind}`)}</Text></Section>
            <Section label={t('events.dates')}><Text>{dates}</Text></Section>
            {places !== null && <Section label={t('events.place')}><Text>{places}</Text></Section>}
            {event.website !== null && (
                <Section label={t('events.website')}><Text><TextLink href={event.website}>{event.website}</TextLink></Text></Section>
            )}
            {description.length > 0 && (
                <Section label={t('fields.description')}>
                    <Stack gap="sm">{description.map((line, index) => <Text key={index}>{line}</Text>)}</Stack>
                </Section>
            )}
        </Stack>
    );
}

function Section({label, children}: {readonly label: string; readonly children: ReactNode}) {
    return (
        <Stack gap="xs">
            <Text variant="label" tone="muted">{label}</Text>
            {children}
        </Stack>
    );
}

const SKELETON_CARDS = [1, 2, 3, 4] as const;

/** The compos while they load: the bone of a title over a row of works with their places. */
function ComposSkeleton() {
    return (
        <div data-testid="event-results-skeleton" aria-hidden="true">
            <Stack gap="md">
                <TextSkeleton variant="title"/>
                <CardGrid>
                    {SKELETON_CARDS.map((card) => <li key={card}><SoftwareCardSkeleton><TextSkeleton width="xs"/></SoftwareCardSkeleton></li>)}
                </CardGrid>
            </Stack>
        </div>
    );
}

/** Every compo of the event, each a section of its own that a link to the compo leads to. */
function Compos({event, canChange}: {readonly event: string; readonly canChange: boolean}) {
    const {t} = useTranslation();
    const query = useEventCompoResults();
    const skeleton = useSkeleton(query);
    const {hash} = useLocation();
    const anchor = anchorFromHash(hash);
    const target = skeleton ? undefined : query.data?.find(({id}) => compoAnchor(id) === anchor)?.id;

    // Cached results can appear before the new compo. Scroll once the linked section is present.
    useEffect(() => {
        if (target !== undefined) {
            document.getElementById(compoAnchor(target))?.scrollIntoView();
        }
    }, [target]);

    if (skeleton || query.isPending) {
        return <ComposSkeleton/>;
    }
    if (query.isLoadingError) {
        return null;
    }
    if (query.data.length === 0) {
        return <Text tone="muted">{t('events.noCompos')}</Text>;
    }
    return (
        <Stack gap="xl">
            {query.data.map((compo) => <Compo key={compo.id} event={event} compo={compo} canChange={canChange}/>)}
        </Stack>
    );
}

function anchorFromHash(hash: string): string {
    try {
        return decodeURIComponent(hash.slice(1));
    } catch {
        return '';
    }
}

function Compo({event, compo, canChange}: {readonly event: string; readonly compo: CompoResults; readonly canChange: boolean}) {
    const {t} = useTranslation();
    const headingId = useId();
    return (
        <section id={compoAnchor(compo.id)} aria-labelledby={headingId}>
            <Stack gap="md">
                <Inline gap="md" align="baseline" justify="between" wrap>
                    <Inline gap="md" align="baseline" wrap>
                        <Heading level={2} variant="title" id={headingId}>{compo.title}</Heading>
                        {compo.type !== null && <Text as="span" tone="muted">{t(`events.compoTypes.${compo.type}`)}</Text>}
                    </Inline>
                    {canChange && <Button href={compoEditPath(event, compo.id)} color="secondary" size="sm">{t('events.editCompo')}</Button>}
                </Inline>
                {compo.entries.length === 0 ? (
                    <Text tone="muted">{t('events.noEntries')}</Text>
                ) : (
                    <CardGrid>
                        {compo.entries.map((entry) => (
                            <li key={entry.id}>
                                <SoftwareCard software={entry.software} href={softwarePath(entry.software.id)}>
                                    <Stack gap="xs">
                                        {entry.place === null
                                            ? <Text variant="label" tone="muted">{t('events.noPlace')}</Text>
                                            : <PlaceMark place={entry.place}/>}
                                        {entry.notes !== null && <Text variant="bodySm" tone="muted">{entry.notes}</Text>}
                                    </Stack>
                                </SoftwareCard>
                            </li>
                        ))}
                    </CardGrid>
                )}
            </Stack>
        </section>
    );
}

/** Who touched the entry, when and how, asked for once the block comes into view. */
function History({entry}: {readonly entry: JournaledEntry}) {
    const [ref, visible] = useInViewport();
    return <EntryHistoryProvider entry={entry} enabled={visible}><EntryHistory viewportRef={ref}/></EntryHistoryProvider>;
}
