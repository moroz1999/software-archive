import {afterEach, describe, expect, it, vi} from 'vitest';
import {screen, within} from '@testing-library/react';
import {MemoryRouter} from 'react-router';
import {type components, subscribeSystemErrors, type SystemErrorReport} from '@/shared/api';
import {json, pageResponse, renderWithQueries, stubFetchRoutes} from '@/shared/lib/test';
import {LatestCommentsProvider} from '../model/LatestCommentsProvider';
import {LatestComments} from './LatestComments';

type LatestCommentDto = components['schemas']['LatestCommentDto'];

const ELITE = '00000000-0000-0000-0001-000000000001';
const ELITE_AY = '00000000-0000-0000-0003-000000000001';
const JANE = '00000000-0000-0000-0004-000000000001';
const CREW = '00000000-0000-0000-0005-000000000001';
const GHOST = '00000000-0000-0000-0006-000000000001';

function latest(n: number, target: LatestCommentDto['target'], text: string): LatestCommentDto {
    return {id: `00000000-0000-0000-00cc-00000000000${String(n)}`, author: 'Zork', postedAt: '2026-11-28T10:00:00Z', text, target};
}

const COMMENTS: LatestCommentDto[] = [
    latest(1, {type: 'release', id: ELITE_AY, title: 'Elite AY', softwareId: ELITE}, 'Great music, see https://zxart.ee'),
    latest(2, {type: 'software', id: ELITE, title: 'Elite', softwareId: null}, 'Great game'),
    latest(3, {type: 'author', id: JANE, title: 'Jane Doe', softwareId: null}, 'Great coder'),
    latest(4, {type: 'group', id: CREW, title: 'Crew', softwareId: null}, 'Great crew'),
    latest(5, {type: 'label', id: GHOST, title: 'Ghost', softwareId: null}, 'Who is this?'),
];

function renderLatest(path = '/comments') {
    renderWithQueries(<MemoryRouter initialEntries={[path]}><LatestCommentsProvider><LatestComments/></LatestCommentsProvider></MemoryRouter>);
}

describe(LatestComments, () => {
    afterEach(() => {
        vi.unstubAllGlobals();
    });

    it('lists the comments of the archive as they come, each leading to the comment on the page of what it is about', async () => {
        stubFetchRoutes(new Map([['/api/comments?page=0', json(pageResponse(COMMENTS, {size: 20}))]]));
        renderLatest();

        const items = await screen.findAllByRole('listitem');

        expect(items.map((item) => within(item).getAllByRole('link')[0]?.getAttribute('href'))).toStrictEqual([
            `/software/${ELITE}/releases/${ELITE_AY}#comment-00000000-0000-0000-00cc-000000000001`,
            `/software/${ELITE}#comment-00000000-0000-0000-00cc-000000000002`,
            `/authors/${JANE}#comment-00000000-0000-0000-00cc-000000000003`,
            `/groups/${CREW}#comment-00000000-0000-0000-00cc-000000000004`,
            `/labels/${GHOST}#comment-00000000-0000-0000-00cc-000000000005`,
        ]);
        expect(items.map((item) => within(item).getAllByRole('link')[0]?.textContent)).toStrictEqual(['Elite AY', 'Elite', 'Jane Doe', 'Crew', 'Ghost']);
        expect(items[0]).toHaveTextContent('Zork');
        expect(items[0]).toHaveTextContent('28 November 2026');
        expect(within(items[0] ?? document.body).getByRole('link', {name: 'https://zxart.ee'})).toHaveAttribute('href', 'https://zxart.ee');
    });

    it('asks for the page of the address and leads to the others', async () => {
        stubFetchRoutes(new Map([['/api/comments?page=1', json(pageResponse(COMMENTS, {size: 20, number: 1, totalElements: 45, totalPages: 3}))]]));
        renderLatest('/comments?page=2');

        const pages = await screen.findByRole('navigation', {name: 'Pages'});

        expect(within(pages).getByRole('link', {name: '1'})).toHaveAttribute('href', '/comments');
        expect(within(pages).getByRole('link', {name: '3'})).toHaveAttribute('href', '/comments?page=3');
    });

    it('says when nobody has commented yet', async () => {
        stubFetchRoutes(new Map([['/api/comments?page=0', json(pageResponse([], {size: 20}))]]));
        renderLatest();

        await expect(screen.findByText('No comments yet.')).resolves.toBeInTheDocument();
    });

    it('hands a failed read to the error dialog', async () => {
        const reports: SystemErrorReport[] = [];
        const unsubscribe = subscribeSystemErrors((report) => {
            reports.push(report);
        });
        stubFetchRoutes(new Map([['/api/comments?page=0', json({status: 500}, 500)]]));
        renderLatest();

        await vi.waitFor(() => {
            expect(reports).toHaveLength(1);
        });

        expect(screen.queryByRole('listitem')).not.toBeInTheDocument();

        unsubscribe();
    });
});
