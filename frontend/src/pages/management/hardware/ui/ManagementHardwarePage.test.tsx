import {afterEach, describe, expect, it, vi} from 'vitest';
import {screen, waitFor, within} from '@testing-library/react';
import i18n from 'i18next';
import {createMemoryRouter, RouterProvider} from 'react-router';
import {type components, createQueryClient, subscribeSystemErrors, type SystemErrorReport} from '@/shared/api';
import {json, renderWithQueries, stubFetchRoutes} from '@/shared/lib/test';
import {loadManagementHardwarePage, preloadManagementHardwarePage} from '../index';

const GROUPS = '/api/hardware-groups';
const AY = {code: 'ay', name: 'AY', platforms: [{code: 'specialist' as const, name: 'Специалист'}, {code: 'vector' as const, name: 'Вектор'}], missingLanguages: ['en']};
const VI53 = {code: 'vi53', name: 'ВИ53', platforms: [{code: 'vector' as const, name: 'Вектор'}], missingLanguages: []};
const GROUP_DATA = [
    {code: 'dos', name: 'DOS', hardware: []},
    {code: 'sound', name: 'Звук', hardware: [AY, VI53]},
] satisfies components['schemas']['HardwareGroupDto'][];

function renderRoute() {
    const queryClient = createQueryClient();
    const router = createMemoryRouter([
        {path: '/management/hardware', loader: preloadManagementHardwarePage(queryClient), lazy: {Component: loadManagementHardwarePage}, HydrateFallback: () => null},
    ], {initialEntries: ['/management/hardware']});
    renderWithQueries(<RouterProvider router={router}/>, queryClient);
}

describe('ManagementHardwarePage', () => {
    afterEach(() => {
        vi.unstubAllGlobals();
    });

    it('shows every platform next to its hardware in the table without a separate request per item', async () => {
        await i18n.changeLanguage('ru');
        const fetchMock = stubFetchRoutes(new Map([[GROUPS, json(GROUP_DATA)]]));

        renderRoute();

        const table = within(await screen.findByRole('table', {name: 'Железо'}));
        const ay = within(within(table.getByRole('row', {name: /\bAY\b/u})).getByRole('list'));
        const vi53 = within(within(table.getByRole('row', {name: /ВИ53/u})).getByRole('list'));

        expect(table.getAllByRole('columnheader').map((header) => header.textContent)).toStrictEqual(['Железо', 'Группа', 'Платформы', 'Переводы']);
        expect(ay.getAllByRole('listitem').map((platform) => platform.textContent)).toStrictEqual(['Специалист', 'Вектор']);
        expect(vi53.getAllByRole('listitem').map((platform) => platform.textContent)).toStrictEqual(['Вектор']);
        expect(fetchMock.mock.calls.map(([url]) => url)).toStrictEqual([GROUPS]);
    });

    it('names the missing translation even when the hardware name is shown in the interface language', async () => {
        await i18n.changeLanguage('ru');
        stubFetchRoutes(new Map([[GROUPS, json(GROUP_DATA)]]));

        renderRoute();

        const table = within(await screen.findByRole('table', {name: 'Железо'}));

        expect(within(table.getByRole('row', {name: /\bAY\b/u})).getByText('Нет перевода: английский')).toBeInTheDocument();
        expect(within(table.getByRole('row', {name: /ВИ53/u})).getByText('Все переводы')).toBeInTheDocument();
    });

    it('keeps edit links for hardware and for groups including an empty group', async () => {
        await i18n.changeLanguage('ru');
        stubFetchRoutes(new Map([[GROUPS, json(GROUP_DATA)]]));

        renderRoute();

        const table = within(await screen.findByRole('table', {name: 'Железо'}));
        const emptyGroup = within(table.getByRole('row', {name: /\bDOS\b/u}));

        expect(table.getByRole('link', {name: 'AY'})).toHaveAttribute('href', '/management/hardware/ay/edit');
        expect(within(table.getByRole('row', {name: /\bAY\b/u})).getByRole('link', {name: 'Звук'})).toHaveAttribute('href', '/management/hardware/groups/sound/edit');
        expect(emptyGroup.getByRole('link', {name: 'DOS'})).toHaveAttribute('href', '/management/hardware/groups/dos/edit');
        expect(emptyGroup.getByText('В группе пока нет железа.')).toBeInTheDocument();
    });

    it('reports a failed load to the error dialog without showing an empty table', async () => {
        const reports: SystemErrorReport[] = [];
        const unsubscribe = subscribeSystemErrors((report) => reports.push(report));
        stubFetchRoutes(new Map([[GROUPS, json({detail: 'Internal server error.'}, 500)]]));

        try {
            renderRoute();

            await waitFor(() => {
                expect(reports).toHaveLength(1);
            });

            expect(screen.queryByRole('table')).not.toBeInTheDocument();
        } finally {
            unsubscribe();
        }
    });
});
