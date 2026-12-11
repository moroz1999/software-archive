import {afterEach, describe, expect, it, vi} from 'vitest';
import {screen} from '@testing-library/react';
import {createMemoryRouter, RouterProvider} from 'react-router';
import {createQueryClient} from '@/shared/api';
import {CurrentUserProvider} from '@/entities/users';
import {json, noContent, renderWithQueries, stubFetchAround} from '@/shared/lib/test';
import {loadAuthorViewPage, preloadAuthorViewPage} from '../index';

const ID = '00000000-0000-0000-0003-000000000001';
const ZED = {id: ID, name: 'Zed', realName: null, notes: null, labels: [], locations: [], groups: [], origins: [], added: {by: 'Zed', at: '2026-01-01T00:00:00Z'}, canChange: true};

describe('AuthorViewPage', () => {
    afterEach(() => {
        vi.unstubAllGlobals();
    });

    it('appears with the author when the preload makes it in time', async () => {
        const fetchMock = stubFetchAround(new Map([['/api/auth/me', noContent()], [`/api/authors/${ID}/comments`, json([])], [`/api/authors/${ID}/software`, json([])], [`/api/authors/${ID}/releases`, json([])], [`/api/journal/person/${ID}`, json([])]]), json(ZED));
        const queryClient = createQueryClient();
        const router = createMemoryRouter([
            {path: '/authors/:id', loader: preloadAuthorViewPage(queryClient), lazy: {Component: loadAuthorViewPage}, HydrateFallback: () => null},
        ], {initialEntries: [`/authors/${ID}`]});
        renderWithQueries(<CurrentUserProvider><RouterProvider router={router}/></CurrentUserProvider>, queryClient);

        await expect(screen.findByRole('heading', {level: 1, name: 'Zed'})).resolves.toBeInTheDocument();
        expect(screen.queryByTestId('author-view-skeleton')).not.toBeInTheDocument();
        expect(fetchMock).toHaveBeenCalledExactlyOnceWith(`/api/authors/${ID}`, expect.anything());
    });
});
