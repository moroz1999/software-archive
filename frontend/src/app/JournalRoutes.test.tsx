import {afterEach, describe, expect, it, vi} from 'vitest';
import {render, screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {createQueryClient} from '@/shared/api';
import {json, noContent, pageResponse, stubFetchRoutes} from '@/shared/lib/test';
import {App} from './App';
import {type AppRouter, createAppRouter} from './router';

const MEMBER = {id: '00000000-0000-0000-0009-000000000001', name: 'Zed', email: 'zed@example.com', groups: ['member'], abilities: ['add-entries']};
const ADMIN = {...MEMBER, groups: ['admin', 'member'], abilities: ['add-entries', 'keep-categories']};
const JANE = '00000000-0000-0000-0003-000000000001';
const SPECTRE = '00000000-0000-0000-0004-000000000001';
const ELITE = '00000000-0000-0000-0001-000000000001';
const AY_MOD = '00000000-0000-0000-0007-000000000001';
const GONE = '00000000-0000-0000-0003-000000000009';

/** Zork edited Jane Doe; Zed merged the label Spectre into her; Zork added a release of Elite; a deleted person. */
const ACTIONS = [
    {
        at: '2026-12-03T10:00:00Z', user: 'Zork', action: 'person.update',
        subject: {type: 'person', id: JANE, title: 'Jane Doe'}, target: null,
        parameters: {realName: 'Jane Doe', notes: 'Coder'},
    },
    {
        at: '2026-12-02T10:00:00Z', user: 'Zed', action: 'label.merge-into-person',
        subject: {type: 'label', id: SPECTRE, title: null}, target: {type: 'person', id: JANE, title: 'Jane Doe'},
        parameters: {label: SPECTRE, author: JANE},
    },
    {
        at: '2026-12-01T10:00:00Z', user: 'Zork', action: 'release.create',
        subject: {type: 'release', id: AY_MOD, title: 'Elite AY'}, target: {type: 'software', id: ELITE, title: 'Elite'},
        parameters: {softwareId: ELITE},
    },
    {
        at: '2026-11-30T10:00:00Z', user: null, action: 'person.delete',
        subject: {type: 'person', id: GONE, title: null}, target: null,
        parameters: {id: GONE},
    },
];
const ALL = '/api/journal?page=0&size=50';

function journalPage(items: readonly unknown[], totalElements = items.length) {
    return json(pageResponse(items, {size: 50, totalElements, totalPages: Math.max(1, Math.ceil(totalElements / 50))}));
}

describe('journal routes', () => {
    let router: AppRouter | undefined;

    afterEach(() => {
        router?.dispose();
        router = undefined;
        window.history.replaceState(null, '', '/');
        vi.unstubAllGlobals();
    });

    function openAt(path: string, user: typeof MEMBER | null, journal: ReadonlyMap<string, () => Response> = new Map([[ALL, journalPage(ACTIONS)]])) {
        const fetchMock = stubFetchRoutes(new Map([
            ['/api/auth/me', user === null ? noContent() : json(user)],
            ['/api/platforms', json([])],
            ['/api/categories', json([])],
            ...journal,
        ]));
        window.history.replaceState(null, '', path);
        const queryClient = createQueryClient();
        router = createAppRouter(queryClient);
        render(<App router={router} queryClient={queryClient}/>);
        return fetchMock;
    }

    /** The text of every row of the journal but its header, cell by cell. */
    function rows(): string[][] {
        return within(screen.getByRole('table', {name: 'Journal'})).getAllByRole('row').slice(1)
            .map((row) => within(row).getAllByRole('cell').map((cell) => cell.textContent.replaceAll(/\s+/gu, ' ').trim()));
    }

    it('shows an administrator the latest actions first: when, who, what, on which entry and to which', async () => {
        openAt('/management/journal', ADMIN);

        await expect(screen.findByRole('heading', {level: 1, name: 'Journal'})).resolves.toBeInTheDocument();

        await screen.findByRole('table', {name: 'Journal'});

        expect(rows().map((row) => row.slice(1, 5))).toStrictEqual([
            ['Zork', 'Edited the person', 'Jane Doe', ''],
            ['Zed', 'Merged a label into a person', 'Deleted label', 'Jane Doe'],
            ['Zork', 'Added a release', 'Elite AY', 'Elite'],
            ['Deleted account', 'Deleted the person', 'Deleted person', ''],
        ]);
        expect(rows()[0]?.[0]).toMatch(/^3 December 2026/u);
    });

    it('leads from the journal to the entries that are still there', async () => {
        openAt('/management/journal', ADMIN);
        const table = within(await screen.findByRole('table', {name: 'Journal'}));

        expect(table.getAllByRole('link', {name: 'Jane Doe'}).map((link) => link.getAttribute('href'))).toStrictEqual([`/authors/${JANE}`, `/authors/${JANE}`]);
        expect(table.getByRole('link', {name: 'Elite AY'})).toHaveAttribute('href', `/software/${ELITE}/releases/${AY_MOD}`);
        expect(table.getByRole('link', {name: 'Elite'})).toHaveAttribute('href', `/software/${ELITE}`);
        expect(table.queryByRole('link', {name: 'Deleted person'})).not.toBeInTheDocument();
    });

    it('shows what an action was done with on demand', async () => {
        openAt('/management/journal', ADMIN);
        await screen.findByRole('table', {name: 'Journal'});

        expect(screen.queryByText(/"notes": "Coder"/u)).not.toBeInTheDocument();

        await userEvent.click(within(screen.getByRole('row', {name: /Edited the person/u})).getByRole('button', {name: 'Parameters'}));

        expect(screen.getByText(/"notes": "Coder"/u)).toBeInTheDocument();
    });

    it('finds the actions of a user and on entries of a type, kept in the address', async () => {
        const fetchMock = openAt('/management/journal', ADMIN, new Map([
            [ALL, journalPage(ACTIONS)],
            [`${ALL}&user=zork`, journalPage([ACTIONS[0], ACTIONS[2]])],
            [`${ALL}&user=zork&type=person`, journalPage([ACTIONS[0]])],
        ]));
        await screen.findByRole('table', {name: 'Journal'});

        await userEvent.type(screen.getByRole('searchbox', {name: 'User'}), 'zork');
        await userEvent.click(screen.getByRole('button', {name: 'Find'}));
        await waitFor(() => {
            expect(rows()).toHaveLength(2);
        });
        await userEvent.selectOptions(screen.getByRole('combobox', {name: 'Entry'}), 'People');

        await waitFor(() => {
            expect(rows()).toHaveLength(1);
        });

        expect(router?.state.location.search).toBe('?user=zork&type=person');
        expect(fetchMock.mock.calls.map(([url]) => url)).toContain(`${ALL}&user=zork&type=person`);
    });

    it('opens the search of a shared address', async () => {
        const fetchMock = openAt('/management/journal?user=zork&type=person', ADMIN, new Map([
            [`${ALL}&user=zork&type=person`, journalPage([ACTIONS[0]])],
        ]));

        await screen.findByRole('table', {name: 'Journal'});

        expect(screen.getByRole('searchbox', {name: 'User'})).toHaveValue('zork');
        expect(screen.getByRole('combobox', {name: 'Entry'})).toHaveValue('person');
        expect(fetchMock.mock.calls.filter(([url]) => url === `${ALL}&user=zork&type=person`)).toHaveLength(1);
    });

    it('pages through the journal', async () => {
        openAt('/management/journal', ADMIN, new Map([
            [ALL, journalPage(ACTIONS, 120)],
            ['/api/journal?page=1&size=50', journalPage([ACTIONS[3]], 120)],
        ]));
        await screen.findByRole('table', {name: 'Journal'});

        await userEvent.click(screen.getByRole('link', {name: '2'}));

        await waitFor(() => {
            expect(rows()).toHaveLength(1);
        });

        expect(router?.state.location.search).toBe('?page=2');
    });

    it('says when nothing was done', async () => {
        openAt('/management/journal', ADMIN, new Map([[ALL, journalPage([])]]));

        await expect(screen.findByText('Nothing was done yet.')).resolves.toBeInTheDocument();
    });

    it('is a section of the management', async () => {
        openAt('/management/journal', ADMIN);

        const management = within(await screen.findByRole('navigation', {name: 'Management'}));

        expect(management.getByRole('link', {name: 'Journal'})).toHaveAttribute('aria-current', 'page');
        expect(management.getAllByRole('link')).toHaveLength(6);
    });

    it('hides the journal from a member', async () => {
        openAt('/management/journal', MEMBER);

        await expect(screen.findByRole('heading', {level: 1, name: 'Not found'})).resolves.toBeInTheDocument();
    });

    it('hides the journal from a visitor', async () => {
        openAt('/management/journal', null);

        await expect(screen.findByRole('heading', {level: 1, name: 'Not found'})).resolves.toBeInTheDocument();
    });
});
