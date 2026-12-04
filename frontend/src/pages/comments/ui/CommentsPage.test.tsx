import {afterEach, describe, expect, it, vi} from 'vitest';
import {screen, within} from '@testing-library/react';
import {createMemoryRouter, RouterProvider} from 'react-router';
import {createQueryClient} from '@/shared/api';
import {json, pageResponse, renderWithQueries, stubFetchRoutes} from '@/shared/lib/test';
import {loadCommentsPage, preloadCommentsPage} from '../index';

const ELITE = '00000000-0000-0000-0001-000000000001';

function renderRoute(path: string) {
    const queryClient = createQueryClient();
    const router = createMemoryRouter([
        {path: '/comments', loader: preloadCommentsPage(queryClient), lazy: {Component: loadCommentsPage}, HydrateFallback: () => null},
    ], {initialEntries: [path]});
    renderWithQueries(<RouterProvider router={router}/>, queryClient);
}

describe('CommentsPage', () => {
    afterEach(() => {
        vi.unstubAllGlobals();
    });

    it('preloads the latest comments of the page in the address', async () => {
        const fetchMock = stubFetchRoutes(new Map([
            ['/api/comments?page=1', json(pageResponse([{
                id: '00000000-0000-0000-00cc-000000000001', author: 'Zork', postedAt: '2026-11-28T10:00:00Z', text: 'Great game',
                target: {type: 'software', id: ELITE, title: 'Elite', softwareId: null},
            }], {size: 20, number: 1, totalElements: 21, totalPages: 2}))],
        ]));

        renderRoute('/comments?page=2');

        await expect(screen.findByRole('heading', {level: 1, name: 'Comments'})).resolves.toBeInTheDocument();
        expect(screen.getByText('Great game')).toBeInTheDocument();
        expect(screen.queryByTestId('latest-comments-skeleton')).not.toBeInTheDocument();
        expect(fetchMock).toHaveBeenCalledExactlyOnceWith('/api/comments?page=1', expect.anything());
    });

    it('holds the place of a whole page of comments while they are slow to come', async () => {
        vi.stubGlobal('fetch', vi.fn(() => new Promise(() => undefined)));

        renderRoute('/comments');

        const skeleton = await screen.findByTestId('latest-comments-skeleton');

        expect(within(skeleton).getAllByRole('listitem', {hidden: true})).toHaveLength(20);
    });
});
