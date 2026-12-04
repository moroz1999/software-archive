import {afterEach, describe, expect, it, vi} from 'vitest';
import {screen} from '@testing-library/react';
import {CurrentUserProvider} from '@/entities/users';
import {json, noContent, renderWithQueries, stubFetchRoutes} from '@/shared/lib/test';
import {SoftwareRatingProvider} from '../model/SoftwareRatingProvider';
import {SoftwareRating} from './SoftwareRating';

vi.unmock('@/shared/lib/loading/skeleton-timing');

const ID = '00000000-0000-0000-0001-000000000001';

describe(SoftwareRating, () => {
    afterEach(() => {
        vi.unstubAllGlobals();
    });

    it('keeps its skeleton for half a second once its call starts, even when the rating arrives at once', async () => {
        stubFetchRoutes(new Map([
            [`/api/software/${ID}/rating`, json({rating: 4, votesAmount: 1, myVote: null})],
            ['/api/auth/me', noContent()],
        ]));
        renderWithQueries(<CurrentUserProvider><SoftwareRatingProvider id={ID}><SoftwareRating/></SoftwareRatingProvider></CurrentUserProvider>);

        await new Promise((resolve) => {
            setTimeout(resolve, 200);
        });

        expect(screen.getByTestId('software-rating-skeleton')).toBeInTheDocument();
        await expect(screen.findByRole('img', {name: 'Rating 4 of 5'})).resolves.toBeInTheDocument();
    });
});
