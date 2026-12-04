import {useId} from 'react';
import {useTranslation} from 'react-i18next';
import {eventDatesText, eventPath} from '@/entities/events';
import {eventKindValues, type components} from '@/shared/api';
import {useSkeleton} from '@/shared/lib/loading';
import {Inline} from '@/shared/ui/inline';
import {LoadingState} from '@/shared/ui/loading-state';
import {Pagination} from '@/shared/ui/pagination';
import {Select} from '@/shared/ui/select';
import {Stack} from '@/shared/ui/stack';
import {Table, TableBody, TableCell, TableHead, TableHeaderCell, TableRow, TableSkeleton} from '@/shared/ui/table';
import {Label, Text, TextLink} from '@/shared/ui/typography';
import {eventCatalogHref} from '../model/catalog-filter';
import {useEventCatalog} from '../model/event-catalog-context';

/** The event catalog with its year, kind and order, and its pages, inside an EventCatalogProvider. */
export function EventCatalog() {
    return (
        <Stack gap="lg">
            <Filters/>
            <Events/>
        </Stack>
    );
}

function Filters() {
    const {t} = useTranslation();
    const {filter, years, changing, show} = useEventCatalog();
    const yearId = useId();
    const kindId = useId();
    const orderId = useId();
    return (
        <Inline gap="md" align="end" wrap>
            <Stack gap="xs">
                <Label htmlFor={yearId}>{t('filters.year')}</Label>
                <Select
                    id={yearId}
                    value={filter.year === null ? '' : String(filter.year)}
                    onChange={(raw) => {
                        show({...filter, year: raw === '' ? null : Number(raw), page: 0});
                    }}
                    placeholder={t('events.allYears')}
                    options={(years.data ?? []).map(({year}) => ({value: String(year), label: String(year)}))}
                    disabled={changing}
                />
            </Stack>
            <Stack gap="xs">
                <Label htmlFor={kindId}>{t('events.kind')}</Label>
                <Select
                    id={kindId}
                    value={filter.kind ?? ''}
                    onChange={(raw) => {
                        show({...filter, kind: eventKindValues.find((known) => known === raw) ?? null, page: 0});
                    }}
                    placeholder={t('events.allKinds')}
                    options={eventKindValues.map((kind) => ({value: kind, label: t(`events.kinds.${kind}`)}))}
                    disabled={changing}
                />
            </Stack>
            <Stack gap="xs">
                <Label htmlFor={orderId}>{t('filters.order')}</Label>
                <Select
                    id={orderId}
                    value={filter.byTitle ? 'title' : 'date'}
                    onChange={(raw) => {
                        show({...filter, byTitle: raw === 'title', page: 0});
                    }}
                    options={[{value: 'date', label: t('events.newestFirst')}, {value: 'title', label: t('filters.orderByTitle')}]}
                    disabled={changing}
                />
            </Stack>
        </Inline>
    );
}

type CatalogItem = components['schemas']['EventCatalogItemDto'];

/** Where an event took place as the catalog tells it: its primary venue, online, or not known. */
function placeText(event: CatalogItem, t: (key: string) => string): string {
    if (event.place !== null) {
        return [event.place.city, event.place.country].filter((part) => part !== null).join(', ');
    }
    return t(event.format === 'online' ? 'events.formats.online' : 'events.venueUnknown');
}

/** A whole page of the catalog (docs/data-loading.md). */
const SKELETON_ROWS = 50;

function Events() {
    const {t, i18n} = useTranslation();
    const {filter, events, changing} = useEventCatalog();
    const skeleton = useSkeleton(events);

    if (skeleton || events.isPending) {
        return <div data-testid="event-catalog-skeleton"><TableSkeleton label={t('pages.events')} columns={3} rows={SKELETON_ROWS}/></div>;
    }
    if (events.isLoadingError) {
        // The error dialog shows why it failed (docs/error-handling.md).
        return null;
    }
    if (events.data.content.length === 0) {
        return <Text tone="muted">{t('events.noEvents')}</Text>;
    }
    return (
        <LoadingState loading={changing}>
            <Stack gap="lg">
                <Table label={t('pages.events')}>
                    <TableHead>
                        <TableRow>
                            <TableHeaderCell>{t('fields.title')}</TableHeaderCell>
                            <TableHeaderCell>{t('events.dates')}</TableHeaderCell>
                            <TableHeaderCell>{t('events.place')}</TableHeaderCell>
                        </TableRow>
                    </TableHead>
                    <TableBody>
                        {events.data.content.map((event) => (
                            <TableRow key={event.id}>
                                <TableCell><TextLink href={eventPath(event.id)}>{event.title}</TextLink></TableCell>
                                <TableCell>{eventDatesText(event, i18n.language) ?? t('events.dateUnknown')}</TableCell>
                                <TableCell>{placeText(event, t)}</TableCell>
                            </TableRow>
                        ))}
                    </TableBody>
                </Table>
                <Pagination
                    page={events.data.page.number}
                    totalPages={events.data.page.totalPages}
                    hrefOf={(page) => eventCatalogHref({...filter, page})}
                    disabled={changing}
                />
            </Stack>
        </LoadingState>
    );
}
