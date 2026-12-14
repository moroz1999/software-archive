import {StrictMode} from 'react';
import {afterEach, describe, expect, it, vi} from 'vitest';
import {render, screen, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {type components, createQueryClient} from '@/shared/api';
import {json, noContent, pageResponse, stubFetchAround, stubFetchRoutes, stubGlobalFetch, urlOf} from '@/shared/lib/test';
import {App} from './App';
import {type AppRouter, createAppRouter} from './router';

const ALPHA = {id: '00000000-0000-0000-0001-000000000001', title: 'Fixture Software Alpha', releaseDate: '1985-03-02', screenshots: [], madeBy: [], rating: 0, votesAmount: 0} satisfies components['schemas']['SoftwareListItemDto'];
const ALPHA_DETAILS = {...ALPHA, description: null, platform: {code: 'vector', name: 'Vector'}, hardware: [], categories: [], credits: [], sources: [], links: [], preservation: 'unknown', instructions: null, lineage: {kind: null, reliability: null, rework: [], source: null}, compilationItems: [], compilations: [], origins: [], added: {by: 'Zed', at: '2026-01-01T00:00:00Z'}, canChange: true};
const AY_MOD = '00000000-0000-0000-0007-000000000002';
const AY_MOD_DETAILS = {id: AY_MOD, title: 'Elite AY', version: '1.1', type: 'mod', releaseDate: null, description: null, screenshots: [], archive: null, credits: [], hardware: [], added: {by: 'Zed', at: '2026-01-01T00:00:00Z'}, canChange: true};
const ZED = '00000000-0000-0000-0003-000000000001';
const FINLAND = '00000000-0000-0000-0002-000000000001';
const GAMES = '00000000-0000-0000-00fd-0000000000c1';
const CREW = '00000000-0000-0000-0005-000000000001';
const ZED_DETAILS = {id: ZED, name: 'Zed', realName: null, notes: null, labels: [], locations: [], groups: [{id: CREW, name: 'Crew Ltd', as: null}], origins: [], added: {by: 'Zed', at: '2026-01-01T00:00:00Z'}, canChange: true};
const CREW_DETAILS = {
    id: CREW, name: 'Crew Ltd', notes: null, types: [], labels: [], locations: [],
    members: [{id: ZED, type: 'author', title: 'Zed', name: 'Zed', personId: ZED, personName: null, roles: []}], memberGroups: [], groups: [],
    origins: [], added: {by: 'Zed', at: '2026-01-01T00:00:00Z'},
    canChange: true,
};

/** What every page or the software page loads besides its own data: the platforms of the switch, the releases, the screenshots, maps, covers and adverts, the manuals, the hardware to choose. */
const AROUND = new Map([
    ['/api/platforms', json([{code: 'vector', name: 'Vector'}])],
    ['/api/categories', json([])],
    [`/api/software/${ALPHA.id}/releases`, json([])],
    [`/api/software/${ALPHA.id}/screenshots`, json([])],
    [`/api/software/${ALPHA.id}/maps`, json([])],
    [`/api/software/${ALPHA.id}/covers`, json([])],
    [`/api/software/${ALPHA.id}/adverts`, json([])],
    [`/api/software/${ALPHA.id}/manuals`, json([])],
    [`/api/software/${ALPHA.id}/releases/${AY_MOD}/screenshots`, json([])],
    ['/api/hardware?platform=vector', json([])],
    // A visitor: nobody is signed in.
    ['/api/auth/me', noContent()],
]);

/** Answers what every page loads, every other call with the responses in order. */
function stubFetch(...responses: (() => Response)[]) {
    return stubFetchAround(AROUND, ...responses);
}

/** Answers what every page loads and the given routes. */
function stubRoutes(routes: [string, () => Response][]) {
    return stubFetchRoutes(new Map([...AROUND, ...routes]));
}

describe(App, () => {
    const routers: AppRouter[] = [];

    const queryClient = createQueryClient();

    /** A router follows the browser history until disposed; one left behind would react to the next test. */
    function appRouter(): AppRouter {
        const router = createAppRouter(queryClient);
        routers.push(router);
        return router;
    }

    afterEach(() => {
        routers.forEach((router) => {
            router.dispose();
        });
        routers.length = 0;
        queryClient.clear();
        window.history.replaceState(null, '', '/');
        vi.unstubAllGlobals();
    });

    describe('navigation scroll', () => {
        function stubWindowScroll() {
            // jsdom has no viewport layout. Let scrolling update the position the router reads.
            vi.stubGlobal('scrollY', 0);
            vi.stubGlobal('scrollTo', (_x: number, y: number) => {
                vi.stubGlobal('scrollY', y);
            });
        }

        it('starts a new section at the top and restores positions when going back and forward', async () => {
            stubWindowScroll();
            stubRoutes([
                ['/api/software/latest', json(pageResponse([ALPHA]))],
                ['/api/authors?page=0', json(pageResponse([]))],
                ['/api/countries', json([])],
            ]);
            render(<App router={appRouter()} queryClient={queryClient}/>);
            await screen.findByRole('heading', {level: 1, name: 'Recently added'});

            window.scrollTo(0, 640);
            const menu = screen.getByRole('navigation', {name: 'Main menu'});
            await userEvent.click(within(menu).getByRole('link', {name: 'Authors'}));
            await screen.findByRole('heading', {level: 1, name: 'Authors'});

            expect(window.scrollY).toBe(0);

            window.scrollTo(0, 320);
            window.history.back();
            await screen.findByRole('heading', {level: 1, name: 'Recently added'});

            expect(window.scrollY).toBe(640);

            window.history.forward();
            await screen.findByRole('heading', {level: 1, name: 'Authors'});

            expect(window.scrollY).toBe(320);
        });

        it('starts the next page of a catalog at the top', async () => {
            stubWindowScroll();
            const author = {personId: ZED, labelId: null, name: 'Zed', note: null};
            stubRoutes([
                ['/api/authors?page=0', json(pageResponse([author], {size: 100, totalPages: 2}))],
                ['/api/authors?page=1', json(pageResponse([{...author, name: 'Zed Two'}], {size: 100, number: 1, totalPages: 2}))],
                ['/api/countries', json([])],
            ]);
            window.history.replaceState(null, '', '/authors');
            render(<App router={appRouter()} queryClient={queryClient}/>);
            const pages = await screen.findByRole('navigation', {name: 'Pages'});

            window.scrollTo(0, 640);
            await userEvent.click(within(pages).getByRole('link', {name: '2'}));
            await screen.findByRole('link', {name: 'Zed Two'});

            expect(window.scrollY).toBe(0);
        });

        it('keeps the scroll position while filtering authors by letter and by country', async () => {
            stubWindowScroll();
            const author = {personId: ZED, labelId: null, name: 'Zed', note: null};
            stubRoutes([
                ['/api/authors?page=0', json(pageResponse([author]))],
                ['/api/authors?page=0&letter=Z', json(pageResponse([{...author, name: 'Zed Two'}]))],
                [`/api/authors?page=0&letter=Z&country=${FINLAND}`, json(pageResponse([{...author, name: 'Zed Three'}]))],
                ['/api/countries', json([{id: FINLAND, name: 'Finland'}])],
                [`/api/countries/${FINLAND}/cities`, json([])],
            ]);
            window.history.replaceState(null, '', '/authors');
            render(<App router={appRouter()} queryClient={queryClient}/>);
            await screen.findByRole('link', {name: 'Zed'});

            window.scrollTo(0, 640);
            const letters = screen.getByRole('navigation', {name: 'First letter'});
            await userEvent.click(within(letters).getByRole('link', {name: 'Z'}));
            await screen.findByRole('link', {name: 'Zed Two'});

            expect(window.scrollY).toBe(640);

            await userEvent.selectOptions(screen.getByRole('combobox', {name: 'Country'}), 'Finland');
            await screen.findByRole('link', {name: 'Zed Three'});

            expect(window.scrollY).toBe(640);
        });

        it('keeps the scroll position when choosing a software category', async () => {
            stubWindowScroll();
            const facets = {years: [], countries: [], cities: [], platforms: [], hardware: []};
            stubRoutes([
                ['/api/software?page=0', json({...pageResponse([ALPHA]), facets})],
                [`/api/software?page=0&category=${GAMES}`, json({...pageResponse([{...ALPHA, title: 'Fixture Game'}]), facets})],
                ['/api/categories', json([{id: GAMES, title: 'Games', children: []}])],
                ['/api/countries', json([])],
            ]);
            window.history.replaceState(null, '', '/software');
            render(<App router={appRouter()} queryClient={queryClient}/>);
            const category = await screen.findByRole('link', {name: 'Games'});

            window.scrollTo(0, 640);
            await userEvent.click(category);
            await screen.findByText('Fixture Game');

            expect(window.scrollY).toBe(640);
        });
    });

    it('loads the first page once, even rendered twice in StrictMode', async () => {
        const fetchMock = stubFetch(json(pageResponse([ALPHA])));

        render(<StrictMode><App router={appRouter()} queryClient={queryClient}/></StrictMode>);

        await expect(screen.findByText('Fixture Software Alpha')).resolves.toBeInTheDocument();
        expect(fetchMock).toHaveBeenCalledExactlyOnceWith('/api/software/latest', expect.anything());
    });

    it('opens the sections of the archive from the main menu, which stays over every page', async () => {
        stubRoutes([
            ['/api/software/latest', json(pageResponse([ALPHA], {size: 12}))],
            ['/api/software?page=0', json({...pageResponse([ALPHA]), facets: {years: [], countries: [], cities: [], platforms: [], hardware: [], categories: []}})],
            ['/api/authors?page=0', json(pageResponse([{personId: ZED, labelId: null, name: 'Zed', note: null}], {size: 100}))],
            ['/api/countries', json([])],
            [`/api/authors/${ZED}`, json(ZED_DETAILS)],
        ]);

        render(<App router={appRouter()} queryClient={queryClient}/>);

        await expect(screen.findByRole('heading', {level: 1, name: 'Recently added'})).resolves.toBeInTheDocument();

        const menu = screen.getByRole('navigation', {name: 'Main menu'});

        await userEvent.click(within(menu).getByRole('link', {name: 'Software'}));

        await expect(screen.findByRole('heading', {level: 1, name: 'Software'})).resolves.toBeInTheDocument();

        await userEvent.click(within(menu).getByRole('link', {name: 'Authors'}));

        await expect(screen.findByRole('heading', {level: 1, name: 'Authors'})).resolves.toBeInTheDocument();

        await userEvent.click(await screen.findByRole('link', {name: 'Zed'}));

        await expect(screen.findByRole('heading', {level: 1, name: 'Zed'})).resolves.toBeInTheDocument();
        expect(within(screen.getByRole('navigation', {name: 'Main menu'})).getByRole('link', {name: 'Authors'})).toHaveAttribute('aria-current', 'page');
    });

    it('opens the groups from the main menu, a group from the catalog and its members from the group', async () => {
        stubRoutes([
            ['/api/software/latest', json(pageResponse([ALPHA], {size: 12}))],
            ['/api/groups?page=0', json(pageResponse([{groupId: CREW, labelId: null, name: 'Crew Ltd', note: null}], {size: 100}))],
            ['/api/countries', json([])],
            [`/api/groups/${CREW}`, json(CREW_DETAILS)],
            [`/api/authors/${ZED}`, json(ZED_DETAILS)],
        ]);

        render(<App router={appRouter()} queryClient={queryClient}/>);

        await screen.findByRole('heading', {level: 1, name: 'Recently added'});
        await userEvent.click(within(screen.getByRole('navigation', {name: 'Main menu'})).getByRole('link', {name: 'Groups'}));

        await expect(screen.findByRole('heading', {level: 1, name: 'Groups'})).resolves.toBeInTheDocument();

        await userEvent.click(await screen.findByRole('link', {name: 'Crew Ltd'}));

        await expect(screen.findByRole('heading', {level: 1, name: 'Crew Ltd'})).resolves.toBeInTheDocument();
        expect(within(screen.getByRole('navigation', {name: 'Main menu'})).getByRole('link', {name: 'Groups'})).toHaveAttribute('aria-current', 'page');

        await userEvent.click(within(screen.getByRole('list', {name: 'Members'})).getByRole('link', {name: 'Zed'}));

        await expect(screen.findByRole('heading', {level: 1, name: 'Zed'})).resolves.toBeInTheDocument();

        await userEvent.click(within(screen.getByRole('list', {name: 'Groups'})).getByRole('link', {name: 'Crew Ltd'}));

        await expect(screen.findByRole('heading', {level: 1, name: 'Crew Ltd'})).resolves.toBeInTheDocument();
    });

    it('opens the registration from the account menu', async () => {
        stubFetch(json(pageResponse([])));
        render(<App router={appRouter()} queryClient={queryClient}/>);

        await userEvent.click(await screen.findByRole('button', {name: 'Account'}));
        await userEvent.click(await screen.findByRole('link', {name: 'Register'}));

        await expect(screen.findByRole('heading', {level: 1, name: 'Registration'})).resolves.toBeInTheDocument();
        expect(screen.queryByRole('dialog', {name: 'Account'})).not.toBeInTheDocument();
    });

    it('shows a dismissible session expiry message when the assistant can no longer renew the session', async () => {
        const editor = {
            id: ZED, name: 'Zed', email: 'zed@example.com', groups: ['member', 'ai-assistant'], abilities: ['use-assistant'],
        } satisfies components['schemas']['CurrentUserDto'];
        stubRoutes([
            ['/api/software/latest', json(pageResponse([]))],
            ['/api/auth/me', vi.fn<() => Response>()
                .mockImplementationOnce(json({status: 401, code: 'auth.required'}, 401))
                .mockImplementation(json(editor))],
            ['/api/auth/refresh', vi.fn<() => Response>()
                .mockImplementationOnce(json({accessToken: 'access-jwt'}))
                .mockImplementation(json({status: 401, code: 'auth.session-expired'}, 401))],
            ['/api/assistant/conversations', json({status: 401, code: 'auth.access-token-invalid'}, 401)],
        ]);
        render(<App router={appRouter()} queryClient={queryClient}/>);

        await userEvent.click(await screen.findByRole('button', {name: 'AI assistant'}));
        const assistant = within(screen.getByRole('dialog', {name: 'AI assistant'}));

        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();

        await userEvent.click(assistant.getByRole('button', {name: 'Conversations'}));

        const notice = await screen.findByRole('alertdialog', {name: 'Session expired'});

        expect(within(notice).getByText('Your session has expired. Sign in again.')).toBeInTheDocument();

        await userEvent.click(within(notice).getByRole('button', {name: 'OK'}));

        expect(notice).not.toBeInTheDocument();
    });

    it('shows the not found page for a group that does not exist', async () => {
        stubFetch(json({status: 404, code: 'group.not-found'}, 404));
        window.history.replaceState(null, '', `/groups/${CREW}`);

        render(<App router={appRouter()} queryClient={queryClient}/>);

        await expect(screen.findByRole('heading', {level: 1, name: 'Not found'})).resolves.toBeInTheDocument();
        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
    });

    it('shows the not found page for an author who does not exist', async () => {
        stubFetch(json({status: 404, code: 'author.not-found'}, 404));
        window.history.replaceState(null, '', `/authors/${ZED}`);

        render(<App router={appRouter()} queryClient={queryClient}/>);

        await expect(screen.findByRole('heading', {level: 1, name: 'Not found'})).resolves.toBeInTheDocument();
        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
    });

    it('recovers from a system error through the dialog retry', async () => {
        stubFetch(json({status: 500}, 500), json(pageResponse([ALPHA])));

        render(<App router={appRouter()} queryClient={queryClient}/>);

        await expect(screen.findByRole('alertdialog', {name: 'Something went wrong'})).resolves.toBeInTheDocument();

        await userEvent.click(screen.getByRole('button', {name: 'Retry'}));

        await expect(screen.findByText('Fixture Software Alpha')).resolves.toBeInTheDocument();
        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
    });

    it('shows the saved values on the software page after editing', async () => {
        let details = ALPHA_DETAILS;
        stubGlobalFetch(vi.fn<typeof fetch>((input, init) => {
            const url = urlOf(input);
            if (url === `/api/software/${ALPHA.id}` && init?.method === 'PUT') {
                details = {...ALPHA_DETAILS, title: 'Fixture Software Alpha Plus'};
                return Promise.resolve(noContent()());
            }
            const answers = new Map([
                [`/api/software/${ALPHA.id}`, () => json(details)()],
                [`/api/software/${ALPHA.id}/rating`, json({rating: 0, votesAmount: 0, myVote: null})],
                [`/api/software/${ALPHA.id}/votes`, json([])],
            ]);
            const answer = answers.get(url);
            return answer === undefined ? Promise.reject(new TypeError(`Unexpected fetch: ${url}`)) : Promise.resolve(answer());
        }));
        window.history.replaceState(null, '', `/software/${ALPHA.id}`);

        render(<App router={appRouter()} queryClient={queryClient}/>);

        await userEvent.click(await screen.findByRole('button', {name: 'Actions'}));
        await userEvent.click(screen.getByRole('link', {name: 'Edit'}));
        const title = await screen.findByRole('textbox', {name: 'Title'});
        await userEvent.clear(title);
        await userEvent.type(title, 'Fixture Software Alpha Plus');
        await userEvent.click(screen.getByRole('button', {name: 'Save'}));

        await expect(screen.findByRole('heading', {level: 1, name: 'Fixture Software Alpha Plus'})).resolves.toBeInTheDocument();
    });

    it('shows the not found page for software that does not exist', async () => {
        stubFetch(json({status: 404, code: 'software.not-found'}, 404));
        window.history.replaceState(null, '', `/software/${ALPHA.id}`);

        render(<App router={appRouter()} queryClient={queryClient}/>);

        await expect(screen.findByRole('heading', {level: 1, name: 'Not found'})).resolves.toBeInTheDocument();
        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
    });

    it.each([
        '/software/42', '/software/42/edit', '/software/42/releases/new', `/software/${ALPHA.id}/releases/42/edit`, '/authors/42', '/groups/42',
    ])('shows the not found page for %s without asking the backend', async (path) => {
        const fetchMock = stubFetch(json(ALPHA_DETAILS));
        window.history.replaceState(null, '', path);

        render(<App router={appRouter()} queryClient={queryClient}/>);

        await expect(screen.findByRole('heading', {level: 1, name: 'Not found'})).resolves.toBeInTheDocument();
        expect(fetchMock).not.toHaveBeenCalled();
    });

    it('shows the not found page for an address the app does not know', async () => {
        stubFetch(json(ALPHA_DETAILS));
        window.history.replaceState(null, '', '/nowhere');

        render(<App router={appRouter()} queryClient={queryClient}/>);

        await expect(screen.findByRole('heading', {level: 1, name: 'Not found'})).resolves.toBeInTheDocument();
        expect(screen.getByRole('navigation', {name: 'Main menu'})).toBeInTheDocument();
    });

    it('shows the not found page when the software is deleted meanwhile and then saved', async () => {
        stubFetch(json(ALPHA_DETAILS), json({status: 404, code: 'software.not-found'}, 404));
        window.history.replaceState(null, '', `/software/${ALPHA.id}/edit`);

        render(<App router={appRouter()} queryClient={queryClient}/>);

        await userEvent.click(await screen.findByRole('button', {name: 'Save'}));

        await expect(screen.findByRole('heading', {level: 1, name: 'Not found'})).resolves.toBeInTheDocument();
        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
    });

    it('shows the not found page when the software is deleted meanwhile and then deleted', async () => {
        stubFetch(json(ALPHA_DETAILS), json({status: 404, code: 'software.not-found'}, 404));
        window.history.replaceState(null, '', `/software/${ALPHA.id}/edit`);

        render(<App router={appRouter()} queryClient={queryClient}/>);

        await userEvent.click(await screen.findByRole('button', {name: 'Delete'}));
        await userEvent.click(screen.getByRole('button', {name: 'Delete for good'}));

        await expect(screen.findByRole('heading', {level: 1, name: 'Not found'})).resolves.toBeInTheDocument();
    });

    it('shows the not found page for a release the software does not have', async () => {
        stubRoutes([
            [`/api/software/${ALPHA.id}`, json(ALPHA_DETAILS)],
            ['/api/hardware?platform=vector', json([])],
            [`/api/software/${ALPHA.id}/releases/${AY_MOD}`, json({status: 404, code: 'release.not-found'}, 404)],
        ]);
        window.history.replaceState(null, '', `/software/${ALPHA.id}/releases/${AY_MOD}/edit`);

        render(<App router={appRouter()} queryClient={queryClient}/>);

        await expect(screen.findByRole('heading', {level: 1, name: 'Not found'})).resolves.toBeInTheDocument();
        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
    });

    it('shows the not found page for adding a release to software that does not exist', async () => {
        stubRoutes([[`/api/software/${ALPHA.id}`, json({status: 404, code: 'software.not-found'}, 404)]]);
        window.history.replaceState(null, '', `/software/${ALPHA.id}/releases/new`);

        render(<App router={appRouter()} queryClient={queryClient}/>);

        await expect(screen.findByRole('heading', {level: 1, name: 'Not found'})).resolves.toBeInTheDocument();
    });

    it('shows the not found page when the release is deleted meanwhile and then saved', async () => {
        const fetchMock = stubRoutes([
            [`/api/software/${ALPHA.id}`, json(ALPHA_DETAILS)],
            ['/api/hardware?platform=vector', json([])],
            [`/api/software/${ALPHA.id}/releases/${AY_MOD}`, json(AY_MOD_DETAILS)],
        ]);
        const original = fetchMock.getMockImplementation();
        fetchMock.mockImplementation((input, init) => (init?.method === 'PUT'
            ? Promise.resolve(json({status: 404, code: 'release.not-found'}, 404)())
            : original === undefined ? Promise.reject(new Error('no stub')) : original(input, init)));
        window.history.replaceState(null, '', `/software/${ALPHA.id}/releases/${AY_MOD}/edit`);

        render(<App router={appRouter()} queryClient={queryClient}/>);

        await userEvent.click(await screen.findByRole('button', {name: 'Save'}));

        await expect(screen.findByRole('heading', {level: 1, name: 'Not found'})).resolves.toBeInTheDocument();
    });
});
