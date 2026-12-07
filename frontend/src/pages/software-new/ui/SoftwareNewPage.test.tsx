import {afterEach, beforeAll, describe, expect, it, vi} from 'vitest';
import {screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {createMemoryRouter, RouterProvider} from 'react-router';
import {PlatformSelectionProvider} from '@/entities/platforms';
import {json, renderWithQueries, stubFetchRoutes} from '@/shared/lib/test';
import {loadSoftwareNewPage} from '../index';

const GAMES = '00000000-0000-0000-0006-000000000001';
const ELITE = '00000000-0000-0000-0001-000000000001';

describe('SoftwareNewPage', () => {
    // The page is a chunk of its own: loaded once up front, so its first import does not eat the time of a check.
    beforeAll(async () => {
        await loadSoftwareNewPage();
    });

    afterEach(() => {
        vi.unstubAllGlobals();
    });

    it('adds software and opens the new software page', async () => {
        stubFetchRoutes(new Map([
            ['/api/platforms', json([{code: 'vector', name: 'Vector'}])],
            ['/api/hardware?platform=vector', json([])],
            ['/api/categories', json([])],
            ['/api/software', json({id: ELITE}, 201)],
        ]));
        const router = createMemoryRouter([
            {path: '/software', element: <p>Software list</p>},
            {path: `/software/${ELITE}`, element: <h1>Elite</h1>},
            {path: '/software/new', lazy: {Component: loadSoftwareNewPage}, HydrateFallback: () => null},
        ], {initialEntries: ['/software/new']});
        renderWithQueries(<PlatformSelectionProvider><RouterProvider router={router}/></PlatformSelectionProvider>);

        await expect(screen.findByRole('heading', {level: 1, name: 'Add software'})).resolves.toBeInTheDocument();

        await userEvent.type(screen.getByRole('textbox', {name: 'Title'}), 'Elite');
        await userEvent.selectOptions(screen.getByRole('combobox', {name: 'Platform'}), await screen.findByRole('option', {name: 'Vector'}));
        await userEvent.click(screen.getByRole('button', {name: 'Add software'}));

        await expect(screen.findByRole('heading', {level: 1, name: 'Elite'})).resolves.toBeInTheDocument();
    });

    it('adds software in the categories chosen', async () => {
        const fetchMock = stubFetchRoutes(new Map([
            ['/api/platforms', json([{code: 'vector', name: 'Vector'}])],
            ['/api/hardware?platform=vector', json([])],
            ['/api/categories', json([{id: GAMES, title: 'Games', children: []}])],
            ['/api/software', json({id: ELITE}, 201)],
        ]));
        const router = createMemoryRouter([
            {path: '/software', element: <p>Software list</p>},
            {path: `/software/${ELITE}`, element: <h1>Elite</h1>},
            {path: '/software/new', lazy: {Component: loadSoftwareNewPage}, HydrateFallback: () => null},
        ], {initialEntries: ['/software/new']});
        renderWithQueries(<PlatformSelectionProvider><RouterProvider router={router}/></PlatformSelectionProvider>);

        await userEvent.type(await screen.findByRole('textbox', {name: 'Title'}), 'Elite');
        await userEvent.selectOptions(screen.getByRole('combobox', {name: 'Platform'}), await screen.findByRole('option', {name: 'Vector'}));
        await userEvent.click(await screen.findByRole('checkbox', {name: 'Games'}));
        await userEvent.click(screen.getByRole('button', {name: 'Add software'}));

        await vi.waitFor(() => {
            expect(fetchMock.mock.calls.find((call) => call[1]?.method === 'POST')?.[1]?.body).toContain(`"categories":["${GAMES}"]`);
        });
    });
});
