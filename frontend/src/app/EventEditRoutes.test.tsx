import {afterEach, describe, expect, it, vi} from 'vitest';
import {render, screen, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {type components, createQueryClient} from '@/shared/api';
import {breadcrumbSteps, json, noContent, pageResponse, stubGlobalFetch} from '@/shared/lib/test';
import {App} from './App';
import {type AppRouter, createAppRouter} from './router';

const CC = '00000000-0000-0000-00e0-000000000001';
const TINY = '00000000-0000-0000-00e1-000000000001';
const ELITE = '00000000-0000-0000-0001-000000000001';
const ELITE_BK = '00000000-0000-0000-0001-000000000002';
const ENTRY = '00000000-0000-0000-00e2-000000000001';
const NEW_ENTRY = '00000000-0000-0000-00e2-000000000009';
const FINLAND = '00000000-0000-0000-0002-000000000001';
const HELSINKI = '00000000-0000-0000-0002-000000000011';

const EVENT_URL = `/api/events/${CC}`;
const COMPO_URL = `/api/events/${CC}/compos/${TINY}`;
const ENTRIES_URL = `${COMPO_URL}/entries`;

const EVENT = {
    id: CC, title: 'Chaos Constructions 2024', kind: 'demoparty', format: 'physical',
    startDate: '2024-08-24', endDate: '2024-08-25', year: null,
    description: null, website: null,
    locations: [{countryId: FINLAND, country: 'Finland', cityId: HELSINKI, city: 'Helsinki', primary: true}],
    canChange: true,
} satisfies components['schemas']['EventDetailsDto'];

const COMPO = {
    id: TINY, title: 'Tiny Intro', type: 'intro256', resultsUrl: null,
    event: {id: CC, title: 'Chaos Constructions 2024'}, canChange: true,
} satisfies components['schemas']['CompoDetailsDto'];

const ENTRIES = [
    {id: ENTRY, place: 1, software: {id: ELITE, title: 'Elite', platform: 'Vector'}, notes: null},
] satisfies components['schemas']['CompoEntryDto'][];

const MEMBER = {id: '00000000-0000-0000-0009-000000000001', name: 'Zed', email: 'zed@example.com', groups: ['member'], abilities: ['add-entries']};
const ADMIN = {...MEMBER, groups: ['admin', 'member'], abilities: ['add-entries', 'keep-categories', 'keep-events']};

type Answer = () => Response | Promise<Response>;
type Routes = Readonly<Record<string, Answer>>;

function urlOf(input: Parameters<typeof fetch>[0]): string {
    return typeof input === 'string' ? input : input instanceof URL ? input.href : input.url;
}

/** Answers every fetch by its method and URL; anything else fails like a network failure, showing up as a system error. */
function stubApi(user: object, routes: Routes) {
    const answers = new Map<string, Answer>([
        ['GET /api/auth/me', json(user)],
        ['GET /api/platforms', json([{code: 'vector', name: 'Vector'}])],
        ['GET /api/categories', json([])],
        ['GET /api/countries', json([{id: FINLAND, name: 'Finland'}])],
        [`GET /api/countries/${FINLAND}/cities`, json([{id: HELSINKI, name: 'Helsinki'}])],
        [`GET ${EVENT_URL}`, json(EVENT)],
        [`GET ${EVENT_URL}/results`, json([])],
        [`GET ${COMPO_URL}`, json(COMPO)],
        [`GET ${ENTRIES_URL}?page=0`, json(pageResponse(ENTRIES, {size: 100}))],
        ['GET /api/events?page=0', json(pageResponse([], {size: 50}))],
        ['GET /api/events/years', json([])],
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

function bodyOf(fetchMock: ReturnType<typeof stubApi>, method: string, url: string): unknown {
    const call = fetchMock.mock.calls.find(([input, init]) => urlOf(input) === url && init?.method === method);
    const body = call?.[1]?.body;
    return typeof body === 'string' ? JSON.parse(body) : undefined;
}

function sent(fetchMock: ReturnType<typeof stubApi>, method: string, url: string): boolean {
    return fetchMock.mock.calls.some(([input, init]) => urlOf(input) === url && init?.method === method);
}

const created = (id: string) => () => new Response(JSON.stringify({id}), {status: 201, headers: {'Content-Type': 'application/json'}});

describe('event editing routes', () => {
    let router: AppRouter | undefined;

    afterEach(() => {
        router?.dispose();
        router = undefined;
        window.history.replaceState(null, '', '/');
        vi.restoreAllMocks();
        vi.unstubAllGlobals();
    });

    function openAt(path: string) {
        window.history.replaceState(null, '', path);
        const queryClient = createQueryClient();
        router = createAppRouter(queryClient);
        render(<App router={router} queryClient={queryClient}/>);
    }

    describe('event form', () => {
        async function openEdit(routes: Routes = {}) {
            const fetchMock = stubApi(ADMIN, routes);
            openAt(`/events/${CC}/edit`);
            await screen.findByRole('heading', {level: 1, name: 'Edit event'});
            return fetchMock;
        }

        it('adds an event with its dates, website and venue, and opens its page', async () => {
            const fetchMock = stubApi(ADMIN, {'POST /api/events': created(CC)});
            openAt('/events/new');
            await screen.findByRole('heading', {level: 1, name: 'Add event'});

            await userEvent.type(screen.getByRole('textbox', {name: 'Title'}), 'Chaos Constructions 2024');
            await userEvent.selectOptions(screen.getByRole('combobox', {name: 'Kind'}), 'Demoparty');
            await userEvent.selectOptions(screen.getByRole('combobox', {name: 'Format'}), 'Physical');
            await userEvent.type(screen.getByLabelText('Start date'), '2024-08-24');
            await userEvent.type(screen.getByLabelText('End date'), '2024-08-25');
            await userEvent.type(screen.getByRole('textbox', {name: 'Website'}), 'https://chaosconstructions.ru');
            await userEvent.type(screen.getByRole('textbox', {name: 'Description'}), 'The oldest party');
            await userEvent.click(screen.getByRole('button', {name: 'Add location'}));
            await userEvent.selectOptions(screen.getByRole('combobox', {name: 'Country 1'}), await screen.findByRole('option', {name: 'Finland'}));
            await userEvent.selectOptions(screen.getByRole('combobox', {name: 'City 1'}), await screen.findByRole('option', {name: 'Helsinki'}));
            await userEvent.click(screen.getByRole('button', {name: 'Add event'}));

            await expect(screen.findByRole('heading', {level: 1, name: 'Chaos Constructions 2024'})).resolves.toBeInTheDocument();
            expect(window.location.pathname).toBe(`/events/${CC}`);
            expect(bodyOf(fetchMock, 'POST', '/api/events')).toStrictEqual({
                title: 'Chaos Constructions 2024', kind: 'demoparty', format: 'physical',
                startDate: '2024-08-24', endDate: '2024-08-25', year: null,
                description: 'The oldest party', website: 'https://chaosconstructions.ru',
                locations: [{country: FINLAND, city: HELSINKI, primary: true}],
            });
        });

        it('keeps only a year when the start date is not known', async () => {
            const fetchMock = stubApi(ADMIN, {'POST /api/events': created(CC)});
            openAt('/events/new');
            await screen.findByRole('heading', {level: 1, name: 'Add event'});

            await userEvent.type(screen.getByRole('textbox', {name: 'Title'}), 'Year Party');
            await userEvent.type(screen.getByRole('spinbutton', {name: 'Year'}), '1995');
            await userEvent.click(screen.getByRole('button', {name: 'Add event'}));

            await vi.waitFor(() => {
                expect(bodyOf(fetchMock, 'POST', '/api/events')).toMatchObject({startDate: null, endDate: null, year: 1995, format: null, kind: 'demoparty'});
            });
        });

        it('takes the year from the start date once one is given', async () => {
            await openEdit();

            expect(screen.getByRole('spinbutton', {name: 'Year'})).toBeDisabled();
        });

        it('leads back from the editing to the event and the catalog', async () => {
            await openEdit();

            expect(breadcrumbSteps()).toStrictEqual([['Events', '/events'], ['Chaos Constructions 2024', `/events/${CC}`], ['Editing', null]]);
        });

        it('saves the event as edited and returns to its page', async () => {
            const fetchMock = await openEdit({[`PUT ${EVENT_URL}`]: noContent()});

            expect(screen.getByRole('textbox', {name: 'Title'})).toHaveValue('Chaos Constructions 2024');
            expect(screen.getByRole('combobox', {name: 'Country 1'})).toHaveValue(FINLAND);

            await userEvent.clear(screen.getByRole('textbox', {name: 'Title'}));
            await userEvent.type(screen.getByRole('textbox', {name: 'Title'}), 'CC 2024');
            await userEvent.click(screen.getByRole('button', {name: 'Save'}));

            await vi.waitFor(() => {
                expect(window.location.pathname).toBe(`/events/${CC}`);
            });

            expect(bodyOf(fetchMock, 'PUT', EVENT_URL)).toStrictEqual({
                title: 'CC 2024', kind: 'demoparty', format: 'physical',
                startDate: '2024-08-24', endDate: '2024-08-25', year: null,
                description: null, website: null,
                locations: [{country: FINLAND, city: HELSINKI, primary: true}],
            });
        });

        it('checks the title, the order of the dates and the website before sending', async () => {
            const fetchMock = await openEdit();

            await userEvent.clear(screen.getByRole('textbox', {name: 'Title'}));
            await userEvent.clear(screen.getByLabelText('End date'));
            await userEvent.type(screen.getByLabelText('End date'), '2024-08-01');
            await userEvent.type(screen.getByRole('textbox', {name: 'Website'}), 'chaosconstructions.ru');
            await userEvent.click(screen.getByRole('button', {name: 'Save'}));

            expect(screen.getByRole('textbox', {name: 'Title'})).toHaveAccessibleDescription('Enter a title.');
            expect(screen.getByLabelText('End date')).toHaveAccessibleDescription('The end cannot be before the start.');
            expect(screen.getByRole('textbox', {name: 'Website'})).toHaveAccessibleDescription('Enter an address starting with http:// or https://.');
            expect(sent(fetchMock, 'PUT', EVENT_URL)).toBe(false);
        });

        it('locks the venues of an online event and removes the saved ones only once the editor confirms', async () => {
            const fetchMock = await openEdit({[`PUT ${EVENT_URL}`]: noContent()});

            await userEvent.selectOptions(screen.getByRole('combobox', {name: 'Format'}), 'Online');

            expect(screen.getByRole('combobox', {name: 'Country 1'})).toBeDisabled();
            expect(screen.getByRole('button', {name: 'Add location'})).toBeDisabled();

            await userEvent.click(screen.getByRole('button', {name: 'Save'}));
            const confirm = screen.getByRole('alertdialog', {name: 'Remove the venues'});

            expect(confirm).toHaveTextContent('An online event has no venues. Remove its 1 location and save?');

            await userEvent.click(within(confirm).getByRole('button', {name: 'Cancel'}));

            expect(sent(fetchMock, 'PUT', EVENT_URL)).toBe(false);

            await userEvent.click(screen.getByRole('button', {name: 'Save'}));
            await userEvent.click(screen.getByRole('button', {name: 'Remove and save'}));

            await vi.waitFor(() => {
                expect(bodyOf(fetchMock, 'PUT', EVENT_URL)).toMatchObject({format: 'online', locations: []});
            });
        });

        it('shows a refusal of a field under it and one of the whole form at its top', async () => {
            await openEdit({
                [`PUT ${EVENT_URL}`]: json({status: 422, code: 'event.dates-reversed', errors: [{field: 'endDate', code: 'event.dates-reversed'}]}, 422),
            });

            await userEvent.click(screen.getByRole('button', {name: 'Save'}));

            await vi.waitFor(() => {
                expect(screen.getByLabelText('End date')).toHaveAccessibleDescription('The end cannot be before the start.');
            });
        });

        it('says at the top of the form that only an administrator may change events', async () => {
            await openEdit({[`PUT ${EVENT_URL}`]: json({status: 403, code: 'access.denied'}, 403)});

            await userEvent.click(screen.getByRole('button', {name: 'Save'}));

            await expect(screen.findByText('Only an administrator may change events.')).resolves.toBeInTheDocument();
        });

        it('hands a failure of saving to the error dialog, keeping what was typed', async () => {
            await openEdit({[`PUT ${EVENT_URL}`]: json({status: 500}, 500)});

            await userEvent.type(screen.getByRole('textbox', {name: 'Title'}), '!');
            await userEvent.click(screen.getByRole('button', {name: 'Save'}));

            await expect(screen.findByRole('alertdialog', {name: 'Something went wrong'})).resolves.toBeInTheDocument();
            expect(screen.getByRole('textbox', {name: 'Title'})).toHaveValue('Chaos Constructions 2024!');
        });

        it('deletes an empty event after confirmation and opens the catalog', async () => {
            const fetchMock = await openEdit({[`DELETE ${EVENT_URL}`]: noContent()});

            await userEvent.click(screen.getByRole('button', {name: 'Delete'}));

            expect(screen.getByRole('alertdialog', {name: 'Delete event'})).toHaveTextContent('Delete “Chaos Constructions 2024” from the archive?');

            await userEvent.click(screen.getByRole('button', {name: 'Delete for good'}));

            await vi.waitFor(() => {
                expect(window.location.pathname).toBe('/events');
            });

            expect(sent(fetchMock, 'DELETE', EVENT_URL)).toBe(true);
        });

        it('shows inside the confirmation that an event with compos is not deleted', async () => {
            await openEdit({[`DELETE ${EVENT_URL}`]: json({status: 422, code: 'event.has-compos'}, 422)});

            await userEvent.click(screen.getByRole('button', {name: 'Delete'}));
            await userEvent.click(screen.getByRole('button', {name: 'Delete for good'}));

            await expect(within(screen.getByRole('alertdialog', {name: 'Delete event'})).findByRole('alert'))
                .resolves.toHaveTextContent('The event still has compos: delete them first.');
        });
    });

    describe('compo form', () => {
        it('adds a compo to the event and opens its results section', async () => {
            const results = [{id: TINY, title: 'Tiny Intro', type: 'intro256', entries: []}] satisfies components['schemas']['CompoResultsDto'][];
            const scroll = vi.spyOn(Element.prototype, 'scrollIntoView');
            let added = false;
            let answer: (response: Response) => void = () => undefined;
            const later = new Promise<Response>((resolve) => {
                answer = resolve;
            });
            const fetchMock = stubApi(ADMIN, {
                [`POST ${EVENT_URL}/compos`]: () => {
                    added = true;
                    return created(TINY)();
                },
                [`GET ${EVENT_URL}/results`]: () => added ? later : json([])(),
            });
            openAt(`/events/${CC}`);

            await screen.findByText('No compos are recorded yet.');
            await userEvent.click(screen.getByRole('link', {name: 'Add compo'}));
            await userEvent.type(await screen.findByRole('textbox', {name: 'Title'}), 'Tiny Intro');
            await userEvent.selectOptions(screen.getByRole('combobox', {name: 'Type'}), '256-byte intro');
            await userEvent.type(screen.getByRole('textbox', {name: 'Results source'}), 'https://cc.org/results.txt');
            await userEvent.click(screen.getByRole('button', {name: 'Add compo'}));

            await vi.waitFor(() => {
                expect(window.location.pathname + window.location.hash).toBe(`/events/${CC}#compo-${TINY}`);
            });

            await screen.findByText('No compos are recorded yet.');
            answer(json(results)());
            const compo = await screen.findByRole('region', {name: 'Tiny Intro'});

            expect(scroll.mock.instances).toContain(compo);
            expect(within(compo).getByRole('link', {name: 'Edit compo'})).toHaveAttribute('href', `/events/${CC}/compos/${TINY}/edit`);
            expect(bodyOf(fetchMock, 'POST', `${EVENT_URL}/compos`)).toStrictEqual({title: 'Tiny Intro', type: 'intro256', resultsUrl: 'https://cc.org/results.txt'});
        });

        it('keeps the compo form and its title when the archive refuses the addition', async () => {
            stubApi(ADMIN, {[`POST ${EVENT_URL}/compos`]: json({status: 403, code: 'event.forbidden'}, 403)});
            openAt(`/events/${CC}/compos/new`);

            await userEvent.type(await screen.findByRole('textbox', {name: 'Title'}), 'Tiny Intro');
            await userEvent.click(screen.getByRole('button', {name: 'Add compo'}));

            await expect(screen.findByText('Only an administrator may change events.')).resolves.toBeInTheDocument();
            expect(screen.getByRole('textbox', {name: 'Title'})).toHaveValue('Tiny Intro');
        });

        it('offers every type of compo and none', async () => {
            stubApi(ADMIN, {});
            openAt(`/events/${CC}/compos/new`);

            const type = await screen.findByRole('combobox', {name: 'Type'});

            expect(within(type).getAllByRole('option')).toHaveLength(33);
            expect(type).toHaveDisplayValue('Not specified');
        });

        it('checks the title before sending', async () => {
            const fetchMock = stubApi(ADMIN, {});
            openAt(`/events/${CC}/compos/new`);
            await screen.findByRole('heading', {level: 1, name: 'Add compo'});

            await userEvent.click(screen.getByRole('button', {name: 'Add compo'}));

            expect(screen.getByRole('textbox', {name: 'Title'})).toHaveAccessibleDescription('Enter a title.');
            expect(sent(fetchMock, 'POST', `${EVENT_URL}/compos`)).toBe(false);
        });

        it('renames a compo and returns to it on the page of its event', async () => {
            const fetchMock = stubApi(ADMIN, {[`PUT ${COMPO_URL}`]: noContent()});
            openAt(`/events/${CC}/compos/${TINY}/edit`);
            await screen.findByRole('heading', {level: 1, name: 'Edit compo'});

            expect(breadcrumbSteps()).toStrictEqual([
                ['Events', '/events'], ['Chaos Constructions 2024', `/events/${CC}`], ['Tiny Intro', `/events/${CC}#compo-${TINY}`], ['Editing', null],
            ]);

            await userEvent.clear(screen.getByRole('textbox', {name: 'Title'}));
            await userEvent.type(screen.getByRole('textbox', {name: 'Title'}), '256 Byte Intro');
            await userEvent.click(screen.getByRole('button', {name: 'Save'}));

            await vi.waitFor(() => {
                expect(window.location.pathname).toBe(`/events/${CC}`);
            });

            expect(window.location.hash).toBe(`#compo-${TINY}`);

            expect(bodyOf(fetchMock, 'PUT', COMPO_URL)).toStrictEqual({title: '256 Byte Intro', type: 'intro256', resultsUrl: null});
        });

        it('shows inside the confirmation that a compo with entries is not deleted', async () => {
            stubApi(ADMIN, {[`DELETE ${COMPO_URL}`]: json({status: 422, code: 'compo.has-entries'}, 422)});
            openAt(`/events/${CC}/compos/${TINY}/edit`);

            await userEvent.click(await screen.findByRole('button', {name: 'Delete'}));
            await userEvent.click(screen.getByRole('button', {name: 'Delete for good'}));

            await expect(within(screen.getByRole('alertdialog', {name: 'Delete compo'})).findByRole('alert'))
                .resolves.toHaveTextContent('The compo still has entries: remove them first.');
        });

        it('deletes an empty compo and opens its event', async () => {
            stubApi(ADMIN, {[`DELETE ${COMPO_URL}`]: noContent()});
            openAt(`/events/${CC}/compos/${TINY}/edit`);

            await userEvent.click(await screen.findByRole('button', {name: 'Delete'}));
            await userEvent.click(screen.getByRole('button', {name: 'Delete for good'}));

            await vi.waitFor(() => {
                expect(window.location.pathname).toBe(`/events/${CC}`);
            });
        });
    });

    describe('entries', () => {
        async function openCompo(routes: Routes = {}) {
            const fetchMock = stubApi(ADMIN, routes);
            openAt(`/events/${CC}/compos/${TINY}/edit`);
            await screen.findByRole('table', {name: 'Results'});
            return fetchMock;
        }

        it('are entered, corrected and removed on the editing of the compo, ranked as the event shows them', async () => {
            await openCompo({[`GET ${ENTRIES_URL}?page=0`]: json(pageResponse([
                ...ENTRIES,
                {id: NEW_ENTRY, place: null, software: {id: ELITE_BK, title: 'Elite', platform: 'BK'}, notes: 'Shown out of competition'},
            ], {size: 100}))});
            const results = screen.getByRole('table', {name: 'Results'});

            expect(within(results).getAllByRole('row').slice(1).map((row) => within(row).getAllByRole('cell').slice(0, 4).map((cell) => cell.textContent)))
                .toStrictEqual([['1', 'Elite', 'Vector', ''], ['—', 'Elite', 'BK', 'Shown out of competition']]);
            expect(screen.getByRole('button', {name: 'Add entry'})).toBeInTheDocument();
            expect(screen.getAllByRole('button', {name: 'Edit entry of Elite'})).toHaveLength(2);
            expect(screen.getAllByRole('button', {name: 'Remove entry of Elite'})).toHaveLength(2);
        });

        it('enters a work found across platforms with its place and notes', async () => {
            const fetchMock = await openCompo({
                'GET /api/software/lookup?query=Elite': json({items: [
                    {id: ELITE, title: 'Elite', platform: 'Vector'},
                    {id: ELITE_BK, title: 'Elite', platform: 'BK'},
                ]}),
                [`POST ${ENTRIES_URL}`]: created(NEW_ENTRY),
            });

            await userEvent.click(screen.getByRole('button', {name: 'Add entry'}));
            const dialog = screen.getByRole('dialog', {name: 'Add entry'});
            await userEvent.type(within(dialog).getByRole('combobox', {name: 'Work'}), 'Elite');
            await userEvent.click(await screen.findByRole('option', {name: 'Elite — BK'}));
            await userEvent.type(within(dialog).getByRole('spinbutton', {name: 'Place'}), '2');
            await userEvent.type(within(dialog).getByRole('textbox', {name: 'Notes'}), 'Party version');
            await userEvent.click(within(dialog).getByRole('button', {name: 'Add'}));

            await vi.waitFor(() => {
                expect(screen.queryByRole('dialog', {name: 'Add entry'})).not.toBeInTheDocument();
            });

            expect(bodyOf(fetchMock, 'POST', ENTRIES_URL)).toStrictEqual({software: ELITE_BK, place: 2, notes: 'Party version'});
            expect(fetchMock.mock.calls.filter(([input]) => urlOf(input) === `${ENTRIES_URL}?page=0`).length).toBeGreaterThan(1);
        });

        it('enters a work with no place recorded', async () => {
            const fetchMock = await openCompo({
                'GET /api/software/lookup?query=Elite': json({items: [{id: ELITE_BK, title: 'Elite', platform: 'BK'}]}),
                [`POST ${ENTRIES_URL}`]: created(NEW_ENTRY),
            });

            await userEvent.click(screen.getByRole('button', {name: 'Add entry'}));
            const dialog = screen.getByRole('dialog', {name: 'Add entry'});
            await userEvent.type(within(dialog).getByRole('combobox', {name: 'Work'}), 'Elite');
            await userEvent.click(await screen.findByRole('option', {name: 'Elite — BK'}));
            await userEvent.click(within(dialog).getByRole('button', {name: 'Add'}));

            await vi.waitFor(() => {
                expect(bodyOf(fetchMock, 'POST', ENTRIES_URL)).toStrictEqual({software: ELITE_BK, place: null, notes: null});
            });
        });

        it('checks the work and the place before sending', async () => {
            const fetchMock = await openCompo();

            await userEvent.click(screen.getByRole('button', {name: 'Add entry'}));
            const dialog = screen.getByRole('dialog', {name: 'Add entry'});
            await userEvent.type(within(dialog).getByRole('spinbutton', {name: 'Place'}), '0');
            await userEvent.click(within(dialog).getByRole('button', {name: 'Add'}));

            expect(within(dialog).getByRole('combobox', {name: 'Work'})).toHaveAccessibleDescription('Choose a work.');
            expect(within(dialog).getByRole('spinbutton', {name: 'Place'})).toHaveAccessibleDescription('Enter a place of 1 or more, or leave it empty.');
            expect(sent(fetchMock, 'POST', ENTRIES_URL)).toBe(false);
        });

        it('shows under the work that it is entered in the compo already or gone from the archive', async () => {
            let answers = 0;
            await openCompo({
                'GET /api/software/lookup?query=Elite': json({items: [{id: ELITE, title: 'Elite', platform: 'Vector'}]}),
                [`POST ${ENTRIES_URL}`]: () => {
                    answers += 1;
                    return answers === 1
                        ? json({status: 409, code: 'compo.entry-duplicate', errors: [{field: 'software', code: 'compo.entry-duplicate'}]}, 409)()
                        : json({status: 422, code: 'compo.software-unknown', errors: [{field: 'software', code: 'compo.software-unknown'}]}, 422)();
                },
            });

            await userEvent.click(screen.getByRole('button', {name: 'Add entry'}));
            const dialog = screen.getByRole('dialog', {name: 'Add entry'});
            await userEvent.type(within(dialog).getByRole('combobox', {name: 'Work'}), 'Elite');
            await userEvent.click(await screen.findByRole('option', {name: 'Elite — Vector'}));
            await userEvent.click(within(dialog).getByRole('button', {name: 'Add'}));

            await vi.waitFor(() => {
                expect(within(dialog).getByRole('combobox', {name: 'Work'})).toHaveAccessibleDescription('This work is entered in the compo already.');
            });

            await userEvent.click(within(dialog).getByRole('button', {name: 'Add'}));

            await vi.waitFor(() => {
                expect(within(dialog).getByRole('combobox', {name: 'Work'})).toHaveAccessibleDescription('The work is not in the archive any more. Reload and try again.');
            });
        });

        it('corrects the place and the notes of one entry', async () => {
            const fetchMock = await openCompo({[`PUT ${ENTRIES_URL}/${ENTRY}`]: noContent()});

            await userEvent.click(screen.getByRole('button', {name: 'Edit entry of Elite'}));
            const dialog = screen.getByRole('dialog', {name: 'Edit entry of Elite'});

            expect(within(dialog).getByRole('spinbutton', {name: 'Place'})).toHaveValue(1);

            await userEvent.clear(within(dialog).getByRole('spinbutton', {name: 'Place'}));
            await userEvent.type(within(dialog).getByRole('textbox', {name: 'Notes'}), 'Disqualified');
            await userEvent.click(within(dialog).getByRole('button', {name: 'Save'}));

            await vi.waitFor(() => {
                expect(bodyOf(fetchMock, 'PUT', `${ENTRIES_URL}/${ENTRY}`)).toStrictEqual({place: null, notes: 'Disqualified'});
            });
        });

        it('removes one entry after confirmation', async () => {
            const fetchMock = await openCompo({[`DELETE ${ENTRIES_URL}/${ENTRY}`]: noContent()});

            await userEvent.click(screen.getByRole('button', {name: 'Remove entry of Elite'}));

            expect(screen.getByRole('alertdialog', {name: 'Remove entry'})).toHaveTextContent('Remove “Elite” from the results of “Tiny Intro”?');

            await userEvent.click(screen.getByRole('button', {name: 'Remove'}));

            await vi.waitFor(() => {
                expect(sent(fetchMock, 'DELETE', `${ENTRIES_URL}/${ENTRY}`)).toBe(true);
            });
        });
    });
});
