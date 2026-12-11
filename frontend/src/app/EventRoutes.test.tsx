import {afterEach, describe, expect, it, vi} from 'vitest';
import {render, screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {type components, createQueryClient} from '@/shared/api';
import {breadcrumbSteps, json, noContent, pageResponse, stubGlobalFetch} from '@/shared/lib/test';
import {App} from './App';
import {type AppRouter, createAppRouter} from './router';

const CC = '00000000-0000-0000-00e0-000000000001';
const DIHALT = '00000000-0000-0000-00e0-000000000002';
const ONLINE = '00000000-0000-0000-00e0-000000000003';
const UNDATED = '00000000-0000-0000-00e0-000000000004';
const TINY = '00000000-0000-0000-00e1-000000000001';
const WILD = '00000000-0000-0000-00e1-000000000002';
const MUSIC = '00000000-0000-0000-00e1-000000000003';
const ELITE = '00000000-0000-0000-0001-000000000001';
const TETRIS = '00000000-0000-0000-0001-000000000002';
const ZERO = '00000000-0000-0000-0001-000000000003';
const FINLAND = '00000000-0000-0000-0002-000000000001';
const HELSINKI = '00000000-0000-0000-0002-000000000011';
const SWEDEN = '00000000-0000-0000-0002-000000000002';

const ITEM = {
    id: CC, title: 'Chaos Constructions 2024', kind: 'demoparty', format: 'physical',
    startDate: '2024-08-24', endDate: '2024-08-25', year: null,
    place: {countryId: FINLAND, country: 'Finland', cityId: HELSINKI, city: 'Helsinki'},
} satisfies components['schemas']['EventCatalogItemDto'];

const CATALOG = [
    ITEM,
    {...ITEM, id: ONLINE, title: 'Online Compo', kind: 'competition', format: 'online', startDate: '2024-05-01', endDate: '2024-05-01', place: null},
    {...ITEM, id: DIHALT, title: 'DiHalt', format: 'physical', startDate: '2023-12-30', endDate: '2024-01-02', place: null},
    {...ITEM, id: '00000000-0000-0000-00e0-000000000005', title: 'Year Party', format: null, startDate: null, endDate: null, year: 1995, place: null},
    {...ITEM, id: '00000000-0000-0000-00e0-000000000006', title: 'Late Party', format: null, startDate: null, endDate: '2000-01-02', year: 1999, place: null},
    {...ITEM, id: UNDATED, title: 'Lost Party', format: null, startDate: null, endDate: null, year: null, place: null},
] satisfies components['schemas']['EventCatalogItemDto'][];

const YEARS = [{year: 2024, events: 2}, {year: 2023, events: 1}] satisfies components['schemas']['EventYearDto'][];

const EVENT = {
    id: CC, title: 'Chaos Constructions 2024', kind: 'demoparty', format: 'physical',
    startDate: '2024-08-24', endDate: '2024-08-25', year: null,
    description: 'The oldest party of the scene', website: 'https://chaosconstructions.ru',
    locations: [
        {countryId: FINLAND, country: 'Finland', cityId: HELSINKI, city: 'Helsinki', primary: true},
        {countryId: SWEDEN, country: 'Sweden', cityId: null, city: null, primary: false},
    ],
    canChange: false,
} satisfies components['schemas']['EventDetailsDto'];

const card = (id: string, title: string) => ({
    id, title, releaseDate: null, screenshots: [], madeBy: ['Ultimate'], rating: 0, votesAmount: 0,
} satisfies components['schemas']['SoftwareListItemDto']);

const RESULTS = [
    {id: MUSIC, title: 'Fast Music', type: null, entries: []},
    {id: TINY, title: 'Tiny Intro', type: 'intro256', entries: [
        {id: '00000000-0000-0000-00e2-000000000001', place: 1, notes: null, software: card(ELITE, 'Elite')},
        {id: '00000000-0000-0000-00e2-000000000002', place: 1, notes: 'Shared first place', software: card(TETRIS, 'Tetris')},
        {id: '00000000-0000-0000-00e2-000000000003', place: 4, notes: null, software: card(ZERO, 'Zero')},
        {id: '00000000-0000-0000-00e2-000000000004', place: null, notes: 'Shown out of competition', software: card('00000000-0000-0000-0001-000000000004', 'Late Demo')},
    ]},
    {id: WILD, title: 'Wild', type: 'wild', entries: [
        {id: '00000000-0000-0000-00e2-000000000005', place: 2, notes: null, software: card(ZERO, 'Zero')},
    ]},
] satisfies components['schemas']['CompoResultsDto'][];

const MEMBER = {id: '00000000-0000-0000-0009-000000000001', name: 'Zed', email: 'zed@example.com', groups: ['member'], abilities: ['add-entries']};
const ADMIN = {...MEMBER, groups: ['admin', 'member'], abilities: ['add-entries', 'keep-categories', 'keep-events']};

type Answer = () => Response | Promise<Response>;

function urlOf(input: Parameters<typeof fetch>[0]): string {
    return typeof input === 'string' ? input : input instanceof URL ? input.href : input.url;
}

/** Answers every fetch by its method and URL; anything else fails like a network failure, showing up as a system error. */
function stubApi(user: object | null, routes: Readonly<Record<string, Answer>>) {
    const answers = new Map<string, Answer>([
        ['GET /api/auth/me', user === null ? noContent() : json(user)],
        ['GET /api/platforms', json([{code: 'vector', name: 'Vector'}, {code: 'bk', name: 'BK'}])],
        ['GET /api/categories', json([])],
        ...Object.entries(routes),
    ]);
    const fetchMock = vi.fn<typeof fetch>((input, init) => {
        const url = urlOf(input);
        const answer = answers.get(`${init?.method ?? 'GET'} ${url}`);
        return answer === undefined ? Promise.reject(new TypeError(`Unexpected fetch: ${url}`)) : Promise.resolve(answer());
    });
    stubGlobalFetch(fetchMock);
    return fetchMock;
}

function catalogRoutes(extra: Readonly<Record<string, Answer>> = {}): Readonly<Record<string, Answer>> {
    return {
        'GET /api/events?page=0': json(pageResponse(CATALOG, {size: 50})),
        'GET /api/events/years': json(YEARS),
        ...extra,
    };
}

function eventRoutes(extra: Readonly<Record<string, Answer>> = {}): Readonly<Record<string, Answer>> {
    return {
        [`GET /api/events/${CC}`]: json(EVENT),
        [`GET /api/events/${CC}/results`]: json(RESULTS),
        [`GET /api/journal/event/${CC}`]: json([]),
        ...extra,
    };
}

/** The section of a compo on the event page, by its title. */
function compoSection(title: string): HTMLElement {
    return screen.getByRole('region', {name: title});
}

/** The titles of the work cards of a compo, in order. */
function cardsOf(section: HTMLElement): string[] {
    return within(section).queryAllByRole('article').map((article) => within(article).getByRole('heading', {level: 3}).textContent);
}

/** The text of every row of a table but its header, cell by cell. */
function rowsOf(table: HTMLElement): string[][] {
    return within(table).getAllByRole('row').slice(1).map((row) => within(row).getAllByRole('cell').map((cell) => cell.textContent));
}

describe('event routes', () => {
    let router: AppRouter | undefined;

    afterEach(() => {
        router?.dispose();
        router = undefined;
        window.history.replaceState(null, '', '/');
        vi.unstubAllGlobals();
    });

    function openAt(path: string) {
        window.history.replaceState(null, '', path);
        const queryClient = createQueryClient();
        router = createAppRouter(queryClient);
        render(<App router={router} queryClient={queryClient}/>);
    }

    describe('catalog', () => {
        it('is opened from the main menu', async () => {
            stubApi(null, {...catalogRoutes(), 'GET /api/software/latest': json(pageResponse([]))});
            openAt('/');

            const menu = await screen.findByRole('navigation', {name: 'Main menu'});
            await userEvent.click(within(menu).getByRole('link', {name: 'Events'}));

            await expect(screen.findByRole('heading', {level: 1, name: 'Events'})).resolves.toBeInTheDocument();
            expect(window.location.pathname).toBe('/events');
        });

        it('lists the events with their dates as recorded and where they took place', async () => {
            stubApi(null, catalogRoutes());
            openAt('/events');

            const table = await screen.findByRole('table', {name: 'Events'});

            expect(rowsOf(table)).toStrictEqual([
                ['Chaos Constructions 2024', '24 August 2024 – 25 August 2024', 'Helsinki, Finland'],
                ['Online Compo', '1 May 2024', 'Online'],
                ['DiHalt', '30 December 2023 – 2 January 2024', 'Venue unknown'],
                ['Year Party', '1995', 'Venue unknown'],
                ['Late Party', '1999 – 2 January 2000', 'Venue unknown'],
                ['Lost Party', 'Date unknown', 'Venue unknown'],
            ]);
            expect(within(table).getByRole('link', {name: 'Chaos Constructions 2024'})).toHaveAttribute('href', `/events/${CC}`);
        });

        it('is browsed by a year kept in the address', async () => {
            stubApi(null, catalogRoutes({
                'GET /api/events?page=0&year=2023': json(pageResponse([CATALOG[2]], {size: 50})),
            }));
            openAt('/events');

            const year = await screen.findByRole('combobox', {name: 'Year'});

            expect(within(year).getAllByRole('option').map((option) => option.textContent)).toStrictEqual(['All years', '2024', '2023']);

            await userEvent.selectOptions(year, '2023');

            await vi.waitFor(() => {
                expect(rowsOf(screen.getByRole('table', {name: 'Events'}))).toHaveLength(1);
            });

            expect(window.location.search).toBe('?year=2023');
        });

        it('opens the year of a shared address and filters by kind and by title order', async () => {
            stubApi(null, catalogRoutes({
                'GET /api/events?page=0&year=2023': json(pageResponse([CATALOG[2]], {size: 50})),
                'GET /api/events?page=0&year=2023&kind=competition': json(pageResponse([], {size: 50})),
                'GET /api/events?page=0&year=2023&kind=competition&order=title': json(pageResponse([], {size: 50})),
            }));
            openAt('/events?year=2023');

            await expect(screen.findByRole('link', {name: 'DiHalt'})).resolves.toBeInTheDocument();
            expect(screen.getByRole('combobox', {name: 'Year'})).toHaveValue('2023');

            await userEvent.selectOptions(screen.getByRole('combobox', {name: 'Kind'}), 'Competition');

            await expect(screen.findByText('No events are recorded yet.')).resolves.toBeInTheDocument();

            await userEvent.selectOptions(screen.getByRole('combobox', {name: 'Order'}), 'By title');

            await vi.waitFor(() => {
                expect(window.location.search).toBe('?year=2023&kind=competition&order=title');
            });
        });

        it('pages through the catalog', async () => {
            stubApi(null, catalogRoutes({
                'GET /api/events?page=0': json(pageResponse([ITEM], {size: 50, totalPages: 2, totalElements: 51})),
                'GET /api/events?page=1': json(pageResponse([{...ITEM, title: 'Next Party'}], {size: 50, number: 1, totalPages: 2, totalElements: 51})),
            }));
            openAt('/events');

            await userEvent.click(within(await screen.findByRole('navigation', {name: 'Pages'})).getByRole('link', {name: '2'}));

            await expect(screen.findByRole('link', {name: 'Next Party'})).resolves.toBeInTheDocument();
            expect(window.location.search).toBe('?page=2');
        });

        it('keeps every event whatever platform is chosen', async () => {
            const fetchMock = stubApi(null, catalogRoutes());
            openAt('/events');
            await screen.findByRole('table', {name: 'Events'});

            await userEvent.selectOptions(screen.getByRole('combobox', {name: 'Platform'}), 'BK');

            expect(rowsOf(screen.getByRole('table', {name: 'Events'}))).toHaveLength(6);
            expect(fetchMock.mock.calls.map(([input]) => urlOf(input)).filter((url) => url.startsWith('/api/events?'))).toStrictEqual(['/api/events?page=0']);
        });

        it('shows a skeleton first when the catalog comes later than the preload window', async () => {
            let answer: (response: Response) => void = () => undefined;
            const later = new Promise<Response>((resolve) => {
                answer = resolve;
            });
            stubApi(null, catalogRoutes({'GET /api/events?page=0': () => later}));
            openAt('/events');

            await screen.findByTestId('event-catalog-skeleton');

            expect(within(screen.getByTestId('event-catalog-skeleton')).getAllByRole('columnheader', {hidden: true})).toHaveLength(3);
            expect(within(screen.getByTestId('event-catalog-skeleton')).getAllByRole('row', {hidden: true})).toHaveLength(51);

            answer(json(pageResponse(CATALOG, {size: 50}))());

            await expect(screen.findByRole('link', {name: 'DiHalt'})).resolves.toBeInTheDocument();
            expect(screen.queryByTestId('event-catalog-skeleton')).not.toBeInTheDocument();
        });

        it('offers adding an event to an administrator only', async () => {
            stubApi(ADMIN, catalogRoutes());
            openAt('/events');

            await expect(screen.findByRole('link', {name: 'Add event'})).resolves.toHaveAttribute('href', '/events/new');
        });

        it('offers a member no adding of events', async () => {
            stubApi(MEMBER, catalogRoutes());
            openAt('/events');
            await screen.findByRole('table', {name: 'Events'});

            expect(screen.queryByRole('link', {name: 'Add event'})).not.toBeInTheDocument();
        });

        it('hands a failure of loading to the error dialog and loads again on retry', async () => {
            let calls = 0;
            stubApi(null, catalogRoutes({
                'GET /api/events?page=0': () => {
                    calls += 1;
                    return calls === 1 ? json({status: 500}, 500)() : json(pageResponse(CATALOG, {size: 50}))();
                },
            }));
            openAt('/events');

            await expect(screen.findByRole('alertdialog', {name: 'Something went wrong'})).resolves.toBeInTheDocument();

            await userEvent.click(screen.getByRole('button', {name: 'Retry'}));

            await expect(screen.findByRole('link', {name: 'DiHalt'})).resolves.toBeInTheDocument();
        });
    });

    describe('event page', () => {
        it('shows the event with its kind, dates, places, website and description', async () => {
            stubApi(null, eventRoutes());
            openAt(`/events/${CC}`);

            await expect(screen.findByRole('heading', {level: 1, name: 'Chaos Constructions 2024'})).resolves.toBeInTheDocument();
            expect(breadcrumbSteps()).toStrictEqual([['Events', '/events'], ['Chaos Constructions 2024', null]]);
            expect(['Demoparty', '24 August 2024 – 25 August 2024', 'Helsinki, Finland; Sweden', 'The oldest party of the scene'].map((text) => screen.queryByText(text) !== null))
                .toStrictEqual([true, true, true, true]);
            expect(screen.getByRole('link', {name: 'https://chaosconstructions.ru'})).toHaveAttribute('href', 'https://chaosconstructions.ru');
        });

        it('shows who touched the event, its compos and their results, when and how, the latest first', async () => {
            stubApi(null, eventRoutes({[`GET /api/journal/event/${CC}`]: json([
                {at: '2026-12-03T10:00:00Z', user: 'Zork', action: 'compo-entry.enter'},
                {at: '2026-11-01T10:00:00Z', user: 'Zork', action: 'compo.create'},
                {at: '2026-03-04T05:06:07Z', user: null, action: 'event.create'},
            ])}));
            openAt(`/events/${CC}`);

            const history = await screen.findByRole('region', {name: 'History'});

            await waitFor(() => {
                expect(within(history).getAllByRole('listitem').map((item) => item.textContent.replaceAll(/\s+/gu, ' ').trim()))
                    .toStrictEqual(['3 December 2026 Zork Entered a work in a compo', '1 November 2026 Zork Added a compo', '4 March 2026 Added the event']);
            });
        });

        it('says an online event took place online', async () => {
            stubApi(null, eventRoutes({[`GET /api/events/${CC}`]: json({...EVENT, format: 'online', locations: []})}));
            openAt(`/events/${CC}`);

            await expect(screen.findByText('Online')).resolves.toBeInTheDocument();
        });

        it('shows every compo under its official title and type, its works as cards ranked by place, unplaced last', async () => {
            stubApi(null, eventRoutes());
            openAt(`/events/${CC}`);

            await screen.findByRole('region', {name: 'Tiny Intro'});
            const tiny = compoSection('Tiny Intro');

            expect(screen.getAllByRole('heading', {level: 2}).map((heading) => heading.textContent)).toStrictEqual(['Fast Music', 'Tiny Intro', 'Wild']);
            expect(within(tiny).getByText('256-byte intro')).toBeInTheDocument();
            expect(cardsOf(tiny)).toStrictEqual(['Elite', 'Tetris', 'Zero', 'Late Demo']);
            expect(cardsOf(compoSection('Wild'))).toStrictEqual(['Zero']);
            expect(within(tiny).getByRole('link', {name: 'Elite'})).toHaveAttribute('href', `/software/${ELITE}`);
        });

        it('shows the place of every work, the first three marked, and its notes', async () => {
            stubApi(null, eventRoutes());
            openAt(`/events/${CC}`);

            await screen.findByRole('region', {name: 'Tiny Intro'});
            const cards = within(compoSection('Tiny Intro')).getAllByRole('article');

            expect(cards.map((article) => within(article).queryByRole('img', {name: /^(Gold|Silver|Bronze)$/u})?.getAttribute('data-medal') ?? null)).toStrictEqual(['gold', 'gold', null, null]);
            expect(within(cards[2] ?? document.body).getByText('4')).toBeInTheDocument();
            expect(within(cards[3] ?? document.body).getByText('No place recorded')).toBeInTheDocument();
            expect(within(cards[1] ?? document.body).getByText('Shared first place')).toBeInTheDocument();
            expect(within(cards[3] ?? document.body).getByText('Shown out of competition')).toBeInTheDocument();
        });

        it('says when a compo has no entries yet and keeps an empty event browsable', async () => {
            stubApi(null, eventRoutes());
            openAt(`/events/${CC}`);

            await screen.findByRole('region', {name: 'Fast Music'});

            expect(within(compoSection('Fast Music')).getByText('No entries are recorded yet.')).toBeInTheDocument();
        });

        it('says when the event has no compos', async () => {
            stubApi(null, eventRoutes({[`GET /api/events/${CC}/results`]: json([])}));
            openAt(`/events/${CC}`);

            await expect(screen.findByText('No compos are recorded yet.')).resolves.toBeInTheDocument();
        });

        it('shows neither a table of compos nor a block of winners', async () => {
            stubApi(null, eventRoutes());
            openAt(`/events/${CC}`);
            await screen.findByRole('region', {name: 'Tiny Intro'});

            expect(screen.queryByRole('table')).not.toBeInTheDocument();
            expect(screen.queryByRole('region', {name: 'Winners'})).not.toBeInTheDocument();
        });

        it('keeps every work whatever platform is chosen', async () => {
            const fetchMock = stubApi(null, eventRoutes());
            openAt(`/events/${CC}`);
            await screen.findByRole('region', {name: 'Tiny Intro'});

            await userEvent.selectOptions(screen.getByRole('combobox', {name: 'Platform'}), 'BK');

            expect(cardsOf(compoSection('Tiny Intro'))).toHaveLength(4);
            expect(fetchMock.mock.calls.filter(([input]) => urlOf(input) === `/api/events/${CC}/results`)).toHaveLength(1);
        });

        it('shows a skeleton first when the results come later than the preload window', async () => {
            let answer: (response: Response) => void = () => undefined;
            const later = new Promise<Response>((resolve) => {
                answer = resolve;
            });
            stubApi(null, eventRoutes({[`GET /api/events/${CC}/results`]: () => later}));
            openAt(`/events/${CC}`);

            await expect(screen.findByTestId('event-results-skeleton')).resolves.toBeInTheDocument();

            answer(json(RESULTS)());

            await expect(screen.findByRole('region', {name: 'Tiny Intro'})).resolves.toBeInTheDocument();
            expect(screen.queryByTestId('event-results-skeleton')).not.toBeInTheDocument();
        });

        it('holds the place of the results too while the event itself is slow to come', async () => {
            stubApi(null, eventRoutes({[`GET /api/events/${CC}`]: () => new Promise<Response>(() => undefined)}));
            openAt(`/events/${CC}`);

            const skeleton = await screen.findByTestId('event-view-skeleton');

            expect(within(skeleton).getByTestId('event-results-skeleton')).toBeInTheDocument();
        });

        it('leads from a work to the work and back through its competition results to the compo on the event page', async () => {
            stubApi(null, {
                ...eventRoutes(),
                [`GET /api/software/${ELITE}`]: json({
                    id: ELITE, title: 'Elite', description: null, platform: {code: 'vector', name: 'Vector'}, hardware: [], categories: [], credits: [],
                    sources: [], links: [], preservation: 'unknown', instructions: null, lineage: {kind: null, reliability: null, rework: [], source: null},
                    compilationItems: [], compilations: [], origins: [], added: {by: 'Zed', at: '2026-01-01T00:00:00Z'}, canChange: false,
                    releaseDate: null, screenshots: [], madeBy: [], rating: 0, votesAmount: 0,
                }),
                [`GET /api/software/${ELITE}/releases`]: json([]),
                [`GET /api/software/${ELITE}/screenshots`]: json([]),
                [`GET /api/software/${ELITE}/maps`]: json([]),
                [`GET /api/software/${ELITE}/covers`]: json([]),
                [`GET /api/software/${ELITE}/adverts`]: json([]),
                [`GET /api/software/${ELITE}/compilation-items`]: json([]),
                [`GET /api/software/${ELITE}/rating`]: json({rating: 0, votesAmount: 0, myVote: null}),
                [`GET /api/software/${ELITE}/votes`]: json([]),
                [`GET /api/software/${ELITE}/comments`]: json([]),
                [`GET /api/software/${ELITE}/compo-entries`]: json([{
                    event: {id: CC, title: 'Chaos Constructions 2024', startDate: '2024-08-24', endDate: '2024-08-25', year: null},
                    entries: [{id: '00000000-0000-0000-00e2-000000000001', compo: {id: TINY, title: 'Tiny Intro'}, place: 1, notes: null}],
                }]),
            });
            openAt(`/events/${CC}`);

            await screen.findByRole('region', {name: 'Tiny Intro'});
            await userEvent.click(within(compoSection('Tiny Intro')).getByRole('link', {name: 'Elite'}));
            const results = await screen.findByRole('region', {name: 'Competition results'});
            await userEvent.click(within(results).getByRole('link', {name: 'Tiny Intro'}));

            await expect(screen.findByRole('region', {name: 'Tiny Intro'})).resolves.toBeInTheDocument();
            expect(window.location.pathname).toBe(`/events/${CC}`);
            expect(window.location.hash).toBe(`#compo-${TINY}`);
            expect(compoSection('Tiny Intro')).toHaveAttribute('id', `compo-${TINY}`);
        });

        it('offers editing the event and adding a compo to whoever may change it', async () => {
            stubApi(ADMIN, eventRoutes({[`GET /api/events/${CC}`]: json({...EVENT, canChange: true})}));
            openAt(`/events/${CC}`);

            await expect(screen.findByRole('link', {name: 'Edit event'})).resolves.toHaveAttribute('href', `/events/${CC}/edit`);
            expect(screen.getByRole('link', {name: 'Add compo'})).toHaveAttribute('href', `/events/${CC}/compos/new`);

            await screen.findByRole('region', {name: 'Tiny Intro'});

            expect(within(compoSection('Tiny Intro')).getByRole('link', {name: 'Edit compo'})).toHaveAttribute('href', `/events/${CC}/compos/${TINY}/edit`);
        });

        it('offers no editing to whoever may not change the event', async () => {
            stubApi(MEMBER, eventRoutes());
            openAt(`/events/${CC}`);
            await screen.findByRole('heading', {level: 1, name: 'Chaos Constructions 2024'});

            expect(screen.queryByRole('link', {name: 'Edit event'})).not.toBeInTheDocument();
            expect(screen.queryByRole('link', {name: 'Add compo'})).not.toBeInTheDocument();

            await screen.findByRole('region', {name: 'Tiny Intro'});

            expect(screen.queryByRole('link', {name: 'Edit compo'})).not.toBeInTheDocument();
        });

        it('shows the not found page for an event not in the archive', async () => {
            stubApi(null, {[`GET /api/events/${UNDATED}`]: json({status: 404, code: 'event.not-found'}, 404)});
            openAt(`/events/${UNDATED}`);

            await expect(screen.findByRole('heading', {level: 1, name: 'Not found'})).resolves.toBeInTheDocument();
        });

        it('shows the not found page for an id that cannot be one, asking nothing', async () => {
            const fetchMock = stubApi(null, {});
            openAt('/events/nonsense');

            await expect(screen.findByRole('heading', {level: 1, name: 'Not found'})).resolves.toBeInTheDocument();
            expect(fetchMock.mock.calls.some(([input]) => urlOf(input).startsWith('/api/events'))).toBe(false);
        });
    });

    describe('compo', () => {
        it('has no page of its own: its works are shown on the page of the event', async () => {
            stubApi(null, eventRoutes());
            openAt(`/events/${CC}/compos/${TINY}`);

            await expect(screen.findByRole('heading', {level: 1, name: 'Not found'})).resolves.toBeInTheDocument();
        });
    });
});
