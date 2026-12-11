import {afterEach, describe, expect, it, vi} from 'vitest';
import {screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {createMemoryRouter, RouterProvider} from 'react-router';
import {createQueryClient} from '@/shared/api';
import {json, noContent, renderWithQueries, stubFetchAround} from '@/shared/lib/test';
import {loadCategoryEditPage, preloadCategoryEditPage} from '../index';

const GAMES = '00000000-0000-0000-0006-000000000001';
const ACTION = '00000000-0000-0000-0006-000000000002';

const TREE: readonly [string, () => Response] = ['/api/categories', json([{id: GAMES, title: 'Games', children: [{id: ACTION, title: 'Action', children: []}]}])];
/** What the page loads besides the category: the tree to choose the parent from, and its history, empty. */
const AROUND = new Map([TREE, [`/api/journal/category/${ACTION}`, json([])]]);

function renderRoute(path = `/management/categories/${ACTION}/edit`) {
    const queryClient = createQueryClient();
    const router = createMemoryRouter([
        {path: '/management/categories', element: <p>Categories list</p>},
        {path: '/categories', element: <p>Old categories list</p>},
        {
            path: '/management/categories/:id/edit',
            loader: preloadCategoryEditPage(queryClient),
            lazy: {Component: loadCategoryEditPage},
            HydrateFallback: () => null,
            errorElement: <p>Not found page</p>,
        },
    ], {initialEntries: [path]});
    renderWithQueries(<RouterProvider router={router}/>, queryClient);
}

describe('CategoryEditPage', () => {
    afterEach(() => {
        vi.unstubAllGlobals();
    });

    it('appears with the category in its form when the preload makes it in time', async () => {
        stubFetchAround(AROUND, json({id: ACTION, titles: {ru: 'Экшен', en: 'Action'}, parentId: GAMES}));

        renderRoute();

        await screen.findByRole('heading', {level: 1, name: 'Edit category'});
        const management = within(screen.getByRole('navigation', {name: 'Management'}));

        expect(management.getByRole('link', {name: 'Categories'})).toHaveAttribute('aria-current', 'page');
        expect(screen.getByRole('textbox', {name: 'Title in Russian'})).toHaveValue('Экшен');
        expect(screen.getByRole('option', {name: 'Games', selected: true})).toBeInTheDocument();
        expect(screen.queryByTestId('category-editor-skeleton')).not.toBeInTheDocument();
    });

    it('shows who touched the category, when and how, the latest first', async () => {
        stubFetchAround(new Map([TREE, [`/api/journal/category/${ACTION}`, json([
            {at: '2026-12-03T10:00:00Z', user: 'Zork', action: 'category.update'},
            {at: '2026-03-04T05:06:07Z', user: 'Zed', action: 'category.create'},
        ])]]), json({id: ACTION, titles: {ru: 'Экшен', en: 'Action'}, parentId: GAMES}));
        renderRoute();

        const history = await screen.findByRole('region', {name: 'History'});

        await waitFor(() => {
            expect(within(history).getAllByRole('listitem').map((item) => item.textContent.replaceAll(/\s+/gu, ' ').trim()))
                .toStrictEqual(['3 December 2026 Zork Edited the category', '4 March 2026 Zed Added the category']);
        });
    });

    it('returns to the categories after saving', async () => {
        stubFetchAround(AROUND, json({id: ACTION, titles: {ru: 'Экшен', en: 'Action'}, parentId: GAMES}), noContent());
        renderRoute();

        await userEvent.click(await screen.findByRole('button', {name: 'Save'}));

        await expect(screen.findByText('Categories list')).resolves.toBeInTheDocument();
    });

    it('returns to the categories after deleting', async () => {
        stubFetchAround(AROUND, json({id: ACTION, titles: {ru: 'Экшен', en: 'Action'}, parentId: GAMES}), noContent());
        renderRoute();

        await userEvent.click(await screen.findByRole('button', {name: 'Delete'}));
        await userEvent.click(screen.getByRole('button', {name: 'Delete for good'}));

        await expect(screen.findByText('Categories list')).resolves.toBeInTheDocument();
    });

    it('is a page that does not exist for an id that cannot be one', async () => {
        const fetchMock = stubFetchAround(AROUND, noContent());

        renderRoute('/management/categories/games/edit');

        await expect(screen.findByText('Not found page')).resolves.toBeInTheDocument();
        expect(fetchMock).not.toHaveBeenCalled();
    });
});
