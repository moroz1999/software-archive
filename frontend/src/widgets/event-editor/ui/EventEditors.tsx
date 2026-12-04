import {useTranslation} from 'react-i18next';
import {useId} from 'react';
import {
    type CompoDetails, CompoDetailsProvider, CompoEntriesProvider, compoEditPath, CompoForm, compoPath, EventDetailsProvider, EventForm,
    CompoFormSkeleton, EventFormSkeleton, eventPath, EVENTS_PATH, PlaceMark, useCompoDetails, useCompoEntries, useEventDetails, useEventForm,
} from '@/entities/events';
import {COUNTRY_REQUIRED_KEY, LocationsEditor} from '@/entities/locations';
import {CreateCompoProvider} from '@/features/event/compo-create';
import {DeleteCompoButton} from '@/features/event/compo-delete';
import {EditCompoProvider} from '@/features/event/compo-edit';
import {CreateEventProvider} from '@/features/event/create';
import {DeleteEventButton} from '@/features/event/delete';
import {EditEventProvider} from '@/features/event/edit';
import {CorrectEntryButton, EnterWorkButton, RemoveEntryButton} from '@/features/event/entries';
import {softwarePath} from '@/entities/software';
import {useSkeleton} from '@/shared/lib/loading';
import {pageParam} from '@/shared/lib/page-param';
import {Button, ButtonSkeleton} from '@/shared/ui/button';
import {Inline} from '@/shared/ui/inline';
import {LoadingState} from '@/shared/ui/loading-state';
import {PageLayout} from '@/shared/ui/page-layout';
import {Pagination} from '@/shared/ui/pagination';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';
import {Table, TableBody, TableCell, TableHead, TableHeaderCell, TableRow, TableSkeleton} from '@/shared/ui/table';
import {Heading, Text, TextLink} from '@/shared/ui/typography';

/** The venues of the event in the form around; an online event has none, so they are locked. */
function EventLocations() {
    const {t} = useTranslation();
    const {values, errors, refusals, changeLocations, busy} = useEventForm();
    return (
        <LocationsEditor
            value={values.locations}
            onChange={changeLocations}
            rowErrors={errors.locations?.map((problem) => (problem === null ? undefined : t(COUNTRY_REQUIRED_KEY)))}
            error={refusals.locations}
            disabled={busy || values.format === 'online'}
        />
    );
}

export interface EventCreatorProps {
    /** Called with the new event's id once it is added. */
    readonly onCreated: (id: string) => void;
}

/** The page of adding an event; Cancel returns to the catalog. */
export function EventCreator({onCreated}: EventCreatorProps) {
    const {t} = useTranslation();
    return (
        <PageLayout title={t('events.addEvent')} breadcrumbs={[{label: t('pages.events'), href: EVENTS_PATH}, {label: t('events.addEvent')}]}>
            <CreateEventProvider onCreated={onCreated}>
                <EventForm
                    submitLabel={t('events.addEvent')}
                    locations={<EventLocations/>}
                    actions={<Button href={EVENTS_PATH} color="secondary">{t('actions.cancel')}</Button>}
                />
            </CreateEventProvider>
        </PageLayout>
    );
}

export interface EventEditorProps {
    readonly id: string;
    readonly onSaved: () => void;
    readonly onDeleted: () => void;
}

/** The page of editing one event: Delete next to the title, the form with Cancel and Save under it. */
export function EventEditor(props: EventEditorProps) {
    return (
        <EventDetailsProvider key={props.id} id={props.id}>
            <LoadedEventEditor {...props}/>
        </EventDetailsProvider>
    );
}

function LoadedEventEditor({id, onSaved, onDeleted}: EventEditorProps) {
    const {t} = useTranslation();
    const query = useEventDetails();
    const skeleton = useSkeleton(query);
    if (skeleton || query.isPending) {
        return <PageLayout title={t('events.editEvent')} breadcrumbs="loading"><div data-testid="event-editor-skeleton"><EventFormSkeleton/></div></PageLayout>;
    }
    if (query.isLoadingError) {
        // The error dialog shows why it failed (docs/error-handling.md).
        return null;
    }
    return (
        <PageLayout
            title={t('events.editEvent')}
            breadcrumbs={[{label: t('pages.events'), href: EVENTS_PATH}, {label: query.data.title, href: eventPath(id)}, {label: t('breadcrumbs.editing')}]}
            actions={<DeleteEventButton event={query.data} onDeleted={onDeleted}/>}
        >
            <EditEventProvider event={query.data} onSaved={onSaved}>
                <EventForm
                    submitLabel={t('actions.save')}
                    locations={<EventLocations/>}
                    actions={<Button href={eventPath(id)} color="secondary">{t('actions.cancel')}</Button>}
                />
            </EditEventProvider>
        </PageLayout>
    );
}

export interface CompoCreatorProps {
    readonly event: string;
    /** Called with the new compo's id once it is added. */
    readonly onCreated: (id: string) => void;
}

/** The page of adding a compo to an event; Cancel returns to the event. */
export function CompoCreator(props: CompoCreatorProps) {
    return (
        <EventDetailsProvider key={props.event} id={props.event}>
            <LoadedCompoCreator {...props}/>
        </EventDetailsProvider>
    );
}

function LoadedCompoCreator({event, onCreated}: CompoCreatorProps) {
    const {t} = useTranslation();
    const query = useEventDetails();
    return (
        <PageLayout
            title={t('events.addCompo')}
            breadcrumbs={query.data === undefined ? (query.isPending ? 'loading' : undefined) : [
                {label: t('pages.events'), href: EVENTS_PATH},
                {label: query.data.title, href: eventPath(event)},
                {label: t('events.addCompo')},
            ]}
        >
            <CreateCompoProvider event={event} onCreated={onCreated}>
                <CompoForm
                    submitLabel={t('events.addCompo')}
                    actions={<Button href={eventPath(event)} color="secondary">{t('actions.cancel')}</Button>}
                />
            </CreateCompoProvider>
        </PageLayout>
    );
}

export interface CompoEditorProps {
    readonly event: string;
    readonly compo: string;
    /** The page of its entries, counted from 0. */
    readonly page: number;
    readonly onSaved: () => void;
    readonly onDeleted: () => void;
}

/** The page of editing one compo: Delete next to the title, the form with Cancel and Save, then its entries, each changed on its own. */
export function CompoEditor(props: CompoEditorProps) {
    return (
        <CompoDetailsProvider key={`${props.event}/${props.compo}`} event={props.event} compo={props.compo}>
            <LoadedCompoEditor {...props}/>
        </CompoDetailsProvider>
    );
}

function LoadedCompoEditor({event, compo, page, onSaved, onDeleted}: CompoEditorProps) {
    const {t} = useTranslation();
    const query = useCompoDetails();
    const skeleton = useSkeleton(query);
    if (skeleton || query.isPending) {
        return <PageLayout title={t('events.editCompo')} breadcrumbs="loading"><div data-testid="compo-editor-skeleton" aria-hidden="true"><Stack gap="xl"><CompoFormSkeleton/><EntriesSkeleton/></Stack></div></PageLayout>;
    }
    if (query.isLoadingError) {
        return null;
    }
    return (
        <PageLayout
            title={t('events.editCompo')}
            breadcrumbs={[
                {label: t('pages.events'), href: EVENTS_PATH},
                {label: query.data.event.title, href: eventPath(event)},
                {label: query.data.title, href: compoPath(event, compo)},
                {label: t('breadcrumbs.editing')},
            ]}
            actions={<DeleteCompoButton compo={{event, id: compo, title: query.data.title}} onDeleted={onDeleted}/>}
        >
            <Stack gap="xl">
                <EditCompoProvider compo={query.data} onSaved={onSaved}>
                    <CompoForm
                        submitLabel={t('actions.save')}
                        actions={<Button href={compoPath(event, compo)} color="secondary">{t('actions.cancel')}</Button>}
                    />
                </EditCompoProvider>
                <CompoEntriesProvider event={event} compo={compo} page={page}>
                    <Entries compo={query.data}/>
                </CompoEntriesProvider>
            </Stack>
        </PageLayout>
    );
}

/** About as many works as enter a compo. */
const SKELETON_ENTRIES = 6;

function EntriesTableSkeleton() {
    const {t} = useTranslation();
    return <TableSkeleton label={t('events.results')} columns={4} rows={SKELETON_ENTRIES} action={<ButtonSkeleton size="sm"/>}/>;
}

/** The entries before the page knows the compo: the bones of the heading and of the button entering a work over their table. */
function EntriesSkeleton() {
    return (
        <Stack gap="md">
            <Inline gap="md" align="center" justify="between">
                <TextSkeleton variant="title"/>
                <ButtonSkeleton/>
            </Inline>
            <EntriesTableSkeleton/>
        </Stack>
    );
}

/** The entries of the compo, ranked as the page of the event shows them, each corrected or removed on its own. */
function Entries({compo}: {readonly compo: CompoDetails}) {
    const {t} = useTranslation();
    const headingId = useId();
    const {page, entries, changing} = useCompoEntries();
    const skeleton = useSkeleton(entries);
    const event = compo.event.id;
    const pageHref = (next: number) => {
        const param = pageParam(next);
        return param === null ? compoEditPath(event, compo.id) : `${compoEditPath(event, compo.id)}?page=${param}`;
    };
    return (
        <section aria-labelledby={headingId}>
            <Stack gap="md">
                <Inline gap="md" align="center" justify="between" wrap>
                    <Heading level={2} variant="title" id={headingId}>{t('events.results')}</Heading>
                    <EnterWorkButton event={event} compo={compo.id}/>
                </Inline>
                {skeleton || entries.isPending ? (
                    <div data-testid="compo-entries-skeleton" aria-hidden="true"><EntriesTableSkeleton/></div>
                ) : entries.isLoadingError ? null : entries.data.content.length === 0 ? (
                    <Text tone="muted">{t('events.noEntries')}</Text>
                ) : (
                    <LoadingState loading={changing}>
                        <Stack gap="lg">
                            <Table label={t('events.results')}>
                                <TableHead>
                                    <TableRow>
                                        <TableHeaderCell>{t('events.placeLabel')}</TableHeaderCell>
                                        <TableHeaderCell>{t('events.work')}</TableHeaderCell>
                                        <TableHeaderCell>{t('fields.platform')}</TableHeaderCell>
                                        <TableHeaderCell>{t('events.notes')}</TableHeaderCell>
                                        <TableHeaderCell/>
                                    </TableRow>
                                </TableHead>
                                <TableBody>
                                    {entries.data.content.map((entry) => (
                                        <TableRow key={entry.id}>
                                            <TableCell><PlaceMark place={entry.place}/></TableCell>
                                            <TableCell><TextLink href={softwarePath(entry.software.id)}>{entry.software.title}</TextLink></TableCell>
                                            <TableCell>{entry.software.platform}</TableCell>
                                            <TableCell>{entry.notes ?? ''}</TableCell>
                                            <TableCell align="end">
                                                <Inline gap="xs" justify="end">
                                                    <CorrectEntryButton event={event} compo={compo.id} entry={entry}/>
                                                    <RemoveEntryButton event={event} compo={compo.id} entry={entry} compoTitle={compo.title}/>
                                                </Inline>
                                            </TableCell>
                                        </TableRow>
                                    ))}
                                </TableBody>
                            </Table>
                            <Pagination page={page} totalPages={entries.data.page.totalPages} hrefOf={pageHref} disabled={changing}/>
                        </Stack>
                    </LoadingState>
                )}
            </Stack>
        </section>
    );
}
