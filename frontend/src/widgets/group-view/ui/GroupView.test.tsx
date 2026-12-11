import {afterEach, describe, expect, it, vi} from 'vitest';
import {screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {MemoryRouter} from 'react-router';
import {subscribeSystemErrors, type SystemErrorReport} from '@/shared/api';
import {CurrentUserProvider} from '@/entities/users';
import {breadcrumbSteps, json, noContent, renderWithQueries, stubFetchAround} from '@/shared/lib/test';
import {GroupView} from './GroupView';

const ID = '00000000-0000-0000-0005-000000000001';
const GHOST = '00000000-0000-0000-0004-000000000099';
const BAND = '00000000-0000-0000-0005-000000000002';
const OLDIES = '00000000-0000-0000-0005-000000000003';
const FEDYA = '00000000-0000-0000-0003-000000000001';
const ZED = '00000000-0000-0000-0003-000000000002';
const CARL = '00000000-0000-0000-0003-000000000003';
const FEDYA_LABEL = '00000000-0000-0000-0004-000000000011';
const ZED_LABEL = '00000000-0000-0000-0004-000000000012';
/** Crew Ltd, known also as Crew and CRW. */
const CREW = {
    id: ID,
    name: 'Crew Ltd',
    notes: 'Since 1990\nand still going',
    types: ['demogroup', 'label'],
    labels: [{id: '00000000-0000-0000-0004-000000000001', name: 'Crew'}, {id: '00000000-0000-0000-0004-000000000002', name: 'CRW'}],
    locations: [
        {countryId: '00000000-0000-0000-0002-000000000002', country: 'Norway', cityId: null, city: null, primary: false},
        {countryId: '00000000-0000-0000-0002-000000000001', country: 'Finland', cityId: '00000000-0000-0000-0002-000000000011', city: 'Helsinki', primary: true},
    ],
    members: [
        {id: GHOST, type: 'author-label', title: 'Ghost', name: 'Ghost', personId: null, personName: null, roles: []},
        {id: CARL, type: 'author', title: 'Carl Real', name: 'Carl Real', personId: CARL, personName: null, roles: []},
        {id: ZED_LABEL, type: 'author-label', title: 'Zed', name: 'Zed', personId: ZED, personName: null, roles: []},
        {id: FEDYA_LABEL, type: 'author-label', title: 'хакер федя', name: 'хакер федя', personId: FEDYA, personName: 'MASTERSOFT', roles: []},
    ],
    memberGroups: [{id: BAND, name: 'Band'}],
    groups: [{id: OLDIES, name: 'Alpha'}],
    origins: [], added: {by: 'Zork', at: '2026-03-04T05:06:07Z'},
    canChange: true,
};

const SOFTWARE_URL = `/api/groups/${ID}/software`;
const RELEASES_URL = `/api/groups/${ID}/releases`;
const NO_RELEASES: readonly [string, () => Response] = [RELEASES_URL, json([])];
/** A public visitor reads the page. */
const ME: readonly [string, () => Response] = ['/api/auth/me', noContent()];
/** The discussion of the group, empty, asked by every view of it. */
const NO_COMMENTS: readonly [string, () => Response] = [`/api/groups/${ID}/comments`, json([])];
/** The history of the group, empty, asked by every view of it. */
const NO_HISTORY: readonly [string, () => Response] = [`/api/journal/group/${ID}`, json([])];
const NO_SOFTWARE = new Map([NO_COMMENTS, ME, NO_HISTORY, [SOFTWARE_URL, json([])], NO_RELEASES, NO_HISTORY]);
const RELEASE_SOFTWARE = '00000000-0000-0000-0001-000000000031';
const RELEASE = '00000000-0000-0000-0007-000000000031';
const ELITE = '00000000-0000-0000-0001-000000000001';
const TETRIS = '00000000-0000-0000-0001-000000000002';

function renderView() {
    renderWithQueries(<CurrentUserProvider><MemoryRouter><GroupView id={ID}/></MemoryRouter></CurrentUserProvider>);
}

function itemsOf(name: string): string[] {
    return within(screen.getByRole('list', {name})).getAllByRole('listitem').map((item) => item.textContent.replaceAll(/\s+/gu, ' ').trim());
}

describe(GroupView, () => {
    const unsubscribers: (() => void)[] = [];

    afterEach(() => {
        vi.unstubAllGlobals();
        unsubscribers.forEach((unsubscribe) => {
            unsubscribe();
        });
        unsubscribers.length = 0;
    });

    it('shows a skeleton until the group arrives', async () => {
        stubFetchAround(NO_SOFTWARE, json(CREW));
        renderView();

        const skeleton = screen.getByTestId('group-view-skeleton');

        expect(['credited-software-skeleton', 'credited-releases-skeleton', 'comments-skeleton'].map((block) => within(skeleton).queryByTestId(block) !== null)).toStrictEqual([true, true, true]);
        expect(screen.getByTestId('breadcrumbs-skeleton')).toBeInTheDocument();
        await expect(screen.findByRole('heading', {level: 1, name: 'Crew Ltd'})).resolves.toBeInTheDocument();
        expect(screen.queryByTestId('group-view-skeleton')).not.toBeInTheDocument();
    });

    it('leads back from the group to the groups', async () => {
        stubFetchAround(NO_SOFTWARE, json(CREW));
        renderView();

        await screen.findByRole('heading', {level: 1, name: 'Crew Ltd'});

        expect(breadcrumbSteps()).toStrictEqual([['Groups', '/groups'], ['Crew Ltd', null]]);
    });


    it('lists the releases the group is credited on as cards with its roles', async () => {
        stubFetchAround(new Map([NO_COMMENTS, ME, NO_HISTORY, [SOFTWARE_URL, json([])], [RELEASES_URL, json([
            {
                id: RELEASE, softwareId: RELEASE_SOFTWARE, softwareTitle: 'Elite', title: 'Elite AY', version: '1.1', type: 'adaptation',
                releaseDate: '1987', screenshots: [], credits: [{as: 'CRW', roles: ['release', 'unknown']}],
            },
        ])]]), json(CREW));
        renderView();

        const releases = await screen.findByRole('region', {name: 'Releases'});
        const release = await within(releases).findByRole('article', {name: 'Elite AY'});

        expect(within(release).getByRole('link', {name: 'Elite AY'})).toHaveAttribute('href', `/software/${RELEASE_SOFTWARE}/releases/${RELEASE}`);
        expect(within(release).getByRole('link', {name: 'Elite'})).toHaveAttribute('href', `/software/${RELEASE_SOFTWARE}`);
        expect(release).toHaveTextContent(/Adaptation.*1987.*1\.1.*as CRWRelease/u);
        expect(release).not.toHaveTextContent('Unknown');
    });

    it('leaves the releases out for the group credited on none', async () => {
        stubFetchAround(NO_SOFTWARE, json(CREW));
        renderView();

        await screen.findByRole('heading', {level: 1});

        await waitFor(() => {
            expect(screen.queryByRole('region', {name: 'Releases'})).not.toBeInTheDocument();
        });
    });

    it('lists the software the group is credited on as cards with its roles', async () => {
        stubFetchAround(new Map([NO_COMMENTS, ME, NO_HISTORY, NO_RELEASES, [SOFTWARE_URL, json([
            {id: ELITE, title: 'Elite', releaseDate: '1985', screenshots: [], madeBy: ['Crew'], credits: [{as: null, roles: ['developer']}]},
            {id: TETRIS, title: 'Tetris', releaseDate: null, screenshots: [], madeBy: [], credits: [{as: 'CRW', roles: ['publisher']}]},
        ])]]), json(CREW));
        renderView();

        const software = await screen.findByRole('region', {name: 'Software'});
        const [elite, tetris] = await within(software).findAllByRole('article');

        expect(elite).toHaveTextContent('Developer');
        expect(tetris).toHaveTextContent('as CRWPublisher');
    });

    it('leads to the editing of the group', async () => {
        stubFetchAround(NO_SOFTWARE, json(CREW));
        renderView();

        const menu = await screen.findByRole('button', {name: 'Actions'});

        expect(screen.queryByRole('link', {name: 'Edit'})).not.toBeInTheDocument();

        await userEvent.click(menu);

        expect(screen.getByRole('link', {name: 'Edit'})).toHaveAttribute('href', `/groups/${ID}/edit`);
    });

    it('shows everything known about the group under the main name', async () => {
        stubFetchAround(NO_SOFTWARE, json(CREW));
        renderView();

        await screen.findByRole('heading', {level: 1, name: 'Crew Ltd'});

        expect(screen.queryByText('Name')).not.toBeInTheDocument();
        expect(itemsOf('Types')).toStrictEqual(['demogroup', 'label']);
        expect(itemsOf('Labels')).toStrictEqual(['Crew', 'CRW']);
        expect(screen.getByText('Since 1990')).toBeInTheDocument();
        expect(screen.getByText('and still going')).toBeInTheDocument();
    });

    it('leads to the page of every label of the group', async () => {
        stubFetchAround(NO_SOFTWARE, json(CREW));
        renderView();

        const labels = await screen.findByRole('list', {name: 'Labels'});

        expect(within(labels).getByRole('link', {name: 'Crew'})).toHaveAttribute('href', '/labels/00000000-0000-0000-0004-000000000001');
        expect(within(labels).getByRole('link', {name: 'CRW'})).toHaveAttribute('href', '/labels/00000000-0000-0000-0004-000000000002');
    });

    it('lists the primary location first, a city with its country', async () => {
        stubFetchAround(NO_SOFTWARE, json(CREW));
        renderView();

        await screen.findByRole('heading', {level: 1, name: 'Crew Ltd'});

        expect(itemsOf('Locations')).toStrictEqual(['Helsinki, Finland', 'Norway']);
    });

    it('lists the members under the labels they were members under, with the main name of the person when it differs', async () => {
        stubFetchAround(NO_SOFTWARE, json(CREW));
        renderView();

        await screen.findByRole('heading', {level: 1, name: 'Crew Ltd'});

        expect(itemsOf('Members')).toStrictEqual(['Ghost', 'Carl Real', 'Zed', 'хакер федя MASTERSOFT']);
    });

    it('leads from every label of a member to its page, and from a person to the person', async () => {
        stubFetchAround(NO_SOFTWARE, json(CREW));
        renderView();

        await screen.findByRole('heading', {level: 1, name: 'Crew Ltd'});
        const members = screen.getByRole('list', {name: 'Members'});

        expect(within(members).getByRole('link', {name: 'хакер федя'})).toHaveAttribute('href', `/labels/${FEDYA_LABEL}`);
        expect(within(members).getByRole('link', {name: 'MASTERSOFT'})).toHaveAttribute('href', `/authors/${FEDYA}`);
        expect(within(members).getByRole('link', {name: 'Zed'})).toHaveAttribute('href', `/labels/${ZED_LABEL}`);
        expect(within(members).getByRole('link', {name: 'Carl Real'})).toHaveAttribute('href', `/authors/${CARL}`);
        expect(within(members).getByRole('link', {name: 'Ghost'})).toHaveAttribute('href', `/labels/${GHOST}`);
    });

    it('shows the known roles of the members and leaves the unknown one out', async () => {
        stubFetchAround(NO_SOFTWARE, json({...CREW, members: [
            {id: ZED, type: 'author', title: 'Zed', name: 'Zed', personId: ZED, personName: null, roles: ['coder']},
            {id: FEDYA, type: 'author', title: 'хакер федя', name: 'хакер федя', personId: FEDYA, personName: null, roles: ['unknown']},
        ]}));
        renderView();

        await screen.findByRole('heading', {level: 1, name: 'Crew Ltd'});

        expect(itemsOf('Members')).toStrictEqual(['ZedCoder', 'хакер федя']);
    });

    it('leads to the groups inside it and to the groups it is inside', async () => {
        stubFetchAround(NO_SOFTWARE, json(CREW));
        renderView();

        await screen.findByRole('heading', {level: 1, name: 'Crew Ltd'});

        expect(within(screen.getByRole('list', {name: 'Member groups'})).getByRole('link', {name: 'Band'})).toHaveAttribute('href', `/groups/${BAND}`);
        expect(within(screen.getByRole('list', {name: 'Member of'})).getByRole('link', {name: 'Alpha'})).toHaveAttribute('href', `/groups/${OLDIES}`);
    });

    it('leaves out what is not known', async () => {
        stubFetchAround(NO_SOFTWARE, json({...CREW, notes: null, types: [], labels: [], locations: [], members: [], memberGroups: [], groups: []}));
        renderView();

        await screen.findByRole('heading', {level: 1, name: 'Crew Ltd'});
        await waitFor(() => {
            expect(screen.queryByRole('region', {name: 'Software'})).not.toBeInTheDocument();
        });

        expect(screen.queryByText('Notes')).not.toBeInTheDocument();
        // The breadcrumbs are the only list left.
        expect(screen.getAllByRole('list')).toStrictEqual([within(screen.getByRole('navigation', {name: 'Breadcrumbs'})).getByRole('list')]);
    });

    it('hands a system error to the error dialog and shows nothing of its own', async () => {
        const reports: SystemErrorReport[] = [];
        unsubscribers.push(subscribeSystemErrors((report) => {
            reports.push(report);
        }));
        stubFetchAround(NO_SOFTWARE, json({status: 500}, 500));
        renderView();

        await vi.waitFor(() => {
            expect(reports).toHaveLength(1);
        });

        expect(reports[0]?.error.kind).toBe('server');
        expect(screen.queryByTestId('group-view-skeleton')).not.toBeInTheDocument();
        expect(screen.queryByRole('heading', {level: 1})).not.toBeInTheDocument();
    });

    it('offers no editing of the group to whoever may not change it', async () => {
        stubFetchAround(NO_SOFTWARE, json({...CREW, canChange: false}));
        renderView();

        await screen.findByRole('heading', {level: 1, name: 'Crew Ltd'});

        expect(screen.queryByRole('button', {name: 'Actions'})).not.toBeInTheDocument();
    });

    it('shows who touched the group, when and how, the latest first', async () => {
        stubFetchAround(new Map([...NO_SOFTWARE, [`/api/journal/group/${ID}`, json([
            {at: '2026-12-03T10:00:00Z', user: 'Zork', action: 'group.update'},
            {at: '2026-11-01T10:00:00Z', user: 'Zed', action: 'label.merge-into-group'},
            {at: '2026-03-04T05:06:07Z', user: null, action: 'group.create'},
        ])]]), json(CREW));
        renderView();

        const history = await screen.findByRole('region', {name: 'History'});

        await waitFor(() => {
            expect(within(history).getAllByRole('listitem').map((item) => item.textContent.replaceAll(/\s+/gu, ' ').trim()))
                .toStrictEqual(['3 December 2026 Zork Edited the group', '1 November 2026 Zed Merged a label into the group', '4 March 2026 Added the group']);
        });
    });

    it('tells who added the group and when', async () => {
        stubFetchAround(NO_SOFTWARE, json(CREW));
        renderView();

        await expect(screen.findByText('Added by Zork on 4 March 2026')).resolves.toBeInTheDocument();
    });

    it('tells only when the group was added once the account of whoever added it is gone', async () => {
        stubFetchAround(NO_SOFTWARE, json({...CREW, added: {by: null, at: '2026-03-04T05:06:07Z'}}));
        renderView();

        await expect(screen.findByText('Added on 4 March 2026')).resolves.toBeInTheDocument();
    });

    it('ends with the discussion of the group', async () => {
        stubFetchAround(new Map([...NO_SOFTWARE, [`/api/groups/${ID}/comments`, json([{
            id: '00000000-0000-0000-00cc-000000000001', author: 'Zork', postedAt: '2026-11-28T10:00:00Z', text: 'Nice one',
            mayEdit: false, mayDelete: false, replies: [],
        }])]]), json(CREW));
        renderView();

        const comments = await screen.findByRole('region', {name: 'Comments'});

        await expect(within(comments).findByText('Nice one')).resolves.toBeInTheDocument();
    });
});
