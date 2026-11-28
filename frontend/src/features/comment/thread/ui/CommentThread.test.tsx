import {afterEach, describe, expect, it, vi} from 'vitest';
import {screen, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {MemoryRouter} from 'react-router';
import {CurrentUserProvider} from '@/entities/users';
import {type components, subscribeSystemErrors, type SystemErrorReport} from '@/shared/api';
import {json, noContent, renderWithQueries, stubGlobalFetch, urlOf} from '@/shared/lib/test';
import {CommentThreadProvider} from '../model/CommentThreadProvider';
import {CommentThread} from './CommentThread';

type CommentDto = components['schemas']['CommentDto'];

const ID = '00000000-0000-0000-0001-000000000001';
const THREAD = `/api/software/${ID}/comments`;
const FIRST = '00000000-0000-0000-00cc-000000000001';
const REPLY = '00000000-0000-0000-00cc-000000000002';
const SECOND = '00000000-0000-0000-00cc-000000000003';
const MEMBER = {id: '00000000-0000-0000-0009-000000000003', name: 'Zed', email: 'zed@example.com', groups: ['member'], abilities: ['add-entries']};

function comment(id: string, author: string, text: string, more: Partial<CommentDto> = {}): CommentDto {
    return {id, author, text, postedAt: '2026-11-28T10:00:00Z', mayEdit: false, mayDelete: false, replies: [], ...more};
}

/** Zork's comment with Zed's reply to it, and Zed's own comment, which Zed may still change. */
const ZORKS = comment(FIRST, 'Zork', 'Great game', {replies: [comment(REPLY, 'Zed', 'Agreed', {postedAt: '2026-11-28T11:00:00Z'})]});
const ZEDS = comment(SECOND, 'Zed', 'Hard though', {postedAt: '2026-11-28T12:00:00Z', mayEdit: true, mayDelete: true});
const DISCUSSION: CommentDto[] = [ZORKS, ZEDS];

type Route = (sent: RequestInit) => Response;

/**
 * Answers by method and path ("POST /api/…"), the discussion in the order given, the last one repeating, and who reads
 * it: the member unless told otherwise.
 */
function stubApi(threads: readonly CommentDto[][], routes: Record<string, Route> = {}, me: () => Response = json(MEMBER)) {
    let read = 0;
    const fetchMock = vi.fn<typeof fetch>((input, init = {}) => {
        const url = urlOf(input);
        const key = `${init.method ?? 'GET'} ${url}`;
        if (key === `GET ${THREAD}`) {
            const thread = threads[Math.min(read, threads.length - 1)] ?? [];
            read += 1;
            return Promise.resolve(json(thread)());
        }
        if (url === '/api/auth/me') {
            return Promise.resolve(me());
        }
        if (url === '/api/auth/refresh') {
            return Promise.resolve(json({status: 401, code: 'auth.required'}, 401)());
        }
        const route = routes[key];
        return route === undefined ? Promise.reject(new TypeError(`Unexpected fetch: ${key}`)) : Promise.resolve(route(init));
    });
    return stubGlobalFetch(fetchMock);
}

/** The bodies sent by method and path, as JSON. */
function sent(fetchMock: ReturnType<typeof stubApi>, key: string): unknown[] {
    return fetchMock.mock.calls
        .filter(([url, init]) => `${init?.method ?? 'GET'} ${urlOf(url)}` === key)
        .map(([, init]) => {
            const body: unknown = typeof init?.body === 'string' ? JSON.parse(init.body) : undefined;
            return body;
        });
}

function renderThread() {
    renderWithQueries(
        <MemoryRouter>
            <CurrentUserProvider>
                <CommentThreadProvider target={{type: 'software', id: ID}} enabled><CommentThread/></CommentThreadProvider>
            </CurrentUserProvider>
        </MemoryRouter>,
    );
}

/** The comment of the discussion holding the text, as its item of the tree: the innermost item holding it. */
async function commentWith(text: string): Promise<HTMLElement> {
    await screen.findByText(text);
    const item = screen.getAllByRole('listitem').filter((candidate) => within(candidate).queryByText(text) !== null).at(-1);
    if (item === undefined) {
        throw new Error(`No comment holds “${text}”`);
    }
    return item;
}

describe(CommentThread, () => {
    const unsubscribers: (() => void)[] = [];

    afterEach(() => {
        vi.unstubAllGlobals();
        unsubscribers.forEach((unsubscribe) => {
            unsubscribe();
        });
        unsubscribers.length = 0;
    });

    function reports(): SystemErrorReport[] {
        const reported: SystemErrorReport[] = [];
        unsubscribers.push(subscribeSystemErrors((report) => {
            reported.push(report);
        }));
        return reported;
    }

    it('shows the discussion as a tree: each comment with its author and day, the replies under it', async () => {
        stubApi([DISCUSSION]);
        renderThread();

        const first = await commentWith('Great game');
        const reply = await commentWith('Agreed');
        const second = await commentWith('Hard though');

        expect(within(screen.getByRole('region', {name: 'Comments'})).getAllByRole('listitem').map((item) => item.id))
            .toStrictEqual([`comment-${FIRST}`, `comment-${REPLY}`, `comment-${SECOND}`]);
        expect(first).toContainElement(reply);
        expect(second).not.toContainElement(reply);
        expect(first).toHaveTextContent('Zork');
        expect(first).toHaveTextContent('28 November 2026');
    });

    it('turns web addresses in a comment into links and keeps the rest as plain text', async () => {
        stubApi([[comment(FIRST, 'Zork', 'See https://zxart.ee/eng/ for more <b>info</b>')]]);
        renderThread();

        const item = await commentWith('Zork');

        expect(within(item).getByRole('link', {name: 'https://zxart.ee/eng/'})).toHaveAttribute('href', 'https://zxart.ee/eng/');
        expect(item).toHaveTextContent('for more <b>info</b>');
    });

    it('says when nobody has commented yet', async () => {
        stubApi([[]]);
        renderThread();

        await expect(screen.findByText('No comments yet.')).resolves.toBeInTheDocument();
    });

    it('lets a public visitor read but neither comment nor reply', async () => {
        stubApi([DISCUSSION], {}, noContent());
        renderThread();

        await commentWith('Great game');

        expect(screen.queryByRole('button', {name: 'Add a comment'})).not.toBeInTheDocument();
        expect(screen.queryByRole('button', {name: 'Reply'})).not.toBeInTheDocument();
    });

    it('offers editing and deleting only of the comments the reader may still change', async () => {
        stubApi([DISCUSSION]);
        renderThread();

        const first = await commentWith('Great game');
        const second = await commentWith('Hard though');

        await expect(within(first).findAllByRole('button', {name: 'Reply'})).resolves.toHaveLength(2);
        expect(within(first).queryByRole('button', {name: 'Edit'})).not.toBeInTheDocument();
        expect(within(first).queryByRole('button', {name: 'Delete'})).not.toBeInTheDocument();
        expect(within(second).getByRole('button', {name: 'Edit'})).toBeInTheDocument();
        expect(within(second).getByRole('button', {name: 'Delete'})).toBeInTheDocument();
    });

    it('posts a new comment and shows the discussion with it', async () => {
        const fetchMock = stubApi(
            [[], [comment(FIRST, 'Zed', 'Great game')]],
            {[`POST ${THREAD}`]: () => json({id: FIRST}, 201)()},
        );
        renderThread();

        await userEvent.click(await screen.findByRole('button', {name: 'Add a comment'}));
        await userEvent.type(screen.getByRole('textbox', {name: 'Comment'}), 'Great game');
        await userEvent.click(screen.getByRole('button', {name: 'Post'}));

        await expect(commentWith('Great game')).resolves.toHaveAttribute('id', `comment-${FIRST}`);
        expect(sent(fetchMock, `POST ${THREAD}`)).toStrictEqual([{text: 'Great game'}]);
        expect(screen.queryByRole('textbox', {name: 'Comment'})).not.toBeInTheDocument();
    });

    it('closes the new comment unsent when cancelled', async () => {
        const fetchMock = stubApi([[]]);
        renderThread();

        await userEvent.click(await screen.findByRole('button', {name: 'Add a comment'}));
        await userEvent.type(screen.getByRole('textbox', {name: 'Comment'}), 'Great game');
        await userEvent.click(screen.getByRole('button', {name: 'Cancel'}));

        expect(screen.queryByRole('textbox', {name: 'Comment'})).not.toBeInTheDocument();
        expect(sent(fetchMock, `POST ${THREAD}`)).toHaveLength(0);
    });

    it('refuses a comment shorter than two characters before sending it', async () => {
        const fetchMock = stubApi([[]]);
        renderThread();

        await userEvent.click(await screen.findByRole('button', {name: 'Add a comment'}));
        await userEvent.type(screen.getByRole('textbox', {name: 'Comment'}), ' a ');
        await userEvent.click(screen.getByRole('button', {name: 'Post'}));

        expect(screen.getByRole('textbox', {name: 'Comment'})).toHaveAccessibleDescription('A comment is 2 to 5000 characters long.');
        expect(sent(fetchMock, `POST ${THREAD}`)).toHaveLength(0);
    });

    it('replies under the comment answered', async () => {
        const answered = [comment(FIRST, 'Zork', 'Great game', {replies: [comment(REPLY, 'Zed', 'Agreed')]})];
        const fetchMock = stubApi(
            [[comment(FIRST, 'Zork', 'Great game')], answered],
            {[`POST /api/comments/${FIRST}/replies`]: () => json({id: REPLY}, 201)()},
        );
        renderThread();

        const first = await commentWith('Great game');
        await userEvent.click(within(first).getByRole('button', {name: 'Reply'}));
        await userEvent.type(within(first).getByRole('textbox', {name: 'Comment'}), 'Agreed');
        await userEvent.click(within(first).getByRole('button', {name: 'Post'}));

        await expect(commentWith('Agreed')).resolves.toHaveAttribute('id', `comment-${REPLY}`);
        expect(within(await commentWith('Great game')).getByText('Agreed')).toBeInTheDocument();
        expect(sent(fetchMock, `POST /api/comments/${FIRST}/replies`)).toStrictEqual([{text: 'Agreed'}]);
    });

    it('edits a comment in place, starting from its text', async () => {
        const fetchMock = stubApi(
            [DISCUSSION, [ZORKS, {...ZEDS, text: 'Hard but fair'}]],
            {[`PUT /api/comments/${SECOND}`]: () => noContent()()},
        );
        renderThread();

        const second = await commentWith('Hard though');
        await userEvent.click(within(second).getByRole('button', {name: 'Edit'}));
        const text = within(second).getByRole('textbox', {name: 'Comment'});

        expect(text).toHaveValue('Hard though');

        await userEvent.clear(text);
        await userEvent.type(text, 'Hard but fair');
        await userEvent.click(within(second).getByRole('button', {name: 'Save'}));

        await expect(screen.findByText('Hard but fair')).resolves.toBeInTheDocument();
        expect(sent(fetchMock, `PUT /api/comments/${SECOND}`)).toStrictEqual([{text: 'Hard but fair'}]);
    });

    it('says inside the form when the time to edit is over', async () => {
        const fetchMock = stubApi([DISCUSSION], {
            [`PUT /api/comments/${SECOND}`]: () => json({status: 422, code: 'comment.edit-time-over'}, 422)(),
        });
        const reported = reports();
        renderThread();

        const second = await commentWith('Hard though');
        await userEvent.click(within(second).getByRole('button', {name: 'Edit'}));
        await userEvent.type(within(second).getByRole('textbox', {name: 'Comment'}), '!');
        await userEvent.click(within(second).getByRole('button', {name: 'Save'}));

        await expect(within(second).findByRole('alert')).resolves.toHaveTextContent('The time to change this comment is over.');
        expect(sent(fetchMock, `PUT /api/comments/${SECOND}`)).toHaveLength(1);
        expect(reported).toHaveLength(0);
    });

    it('deletes a comment with its replies after asking', async () => {
        const fetchMock = stubApi([DISCUSSION, [ZORKS]], {
            [`DELETE /api/comments/${SECOND}`]: () => noContent()(),
        });
        renderThread();

        await userEvent.click(within(await commentWith('Hard though')).getByRole('button', {name: 'Delete'}));

        expect(screen.getByRole('alertdialog', {name: 'Delete comment'})).toHaveTextContent('Delete this comment and every reply to it?');

        await userEvent.click(screen.getByRole('button', {name: 'Delete for good'}));

        await vi.waitFor(() => {
            expect(screen.queryByText('Hard though')).not.toBeInTheDocument();
        });

        expect(sent(fetchMock, `DELETE /api/comments/${SECOND}`)).toHaveLength(1);
        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
    });

    it('deletes nothing when the question is cancelled', async () => {
        const fetchMock = stubApi([DISCUSSION]);
        renderThread();

        await userEvent.click(within(await commentWith('Hard though')).getByRole('button', {name: 'Delete'}));
        await userEvent.click(screen.getByRole('button', {name: 'Cancel'}));

        expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument();
        expect(sent(fetchMock, `DELETE /api/comments/${SECOND}`)).toHaveLength(0);
        expect(screen.getByText('Hard though')).toBeInTheDocument();
    });

    it('says inside the question when the comment is not the reader\'s to delete', async () => {
        stubApi([DISCUSSION], {[`DELETE /api/comments/${SECOND}`]: () => json({status: 403, code: 'comment.not-yours'}, 403)()});
        renderThread();

        await userEvent.click(within(await commentWith('Hard though')).getByRole('button', {name: 'Delete'}));
        await userEvent.click(screen.getByRole('button', {name: 'Delete for good'}));

        await expect(within(screen.getByRole('alertdialog')).findByRole('alert'))
            .resolves.toHaveTextContent('Only the author may change this comment.');
    });

    it('tells a reader whose session ended to sign in to comment', async () => {
        stubApi([[]], {[`POST ${THREAD}`]: () => json({status: 401, code: 'auth.required'}, 401)()});
        renderThread();

        await userEvent.click(await screen.findByRole('button', {name: 'Add a comment'}));
        await userEvent.type(screen.getByRole('textbox', {name: 'Comment'}), 'Great game');
        await userEvent.click(screen.getByRole('button', {name: 'Post'}));

        await expect(screen.findByRole('alert')).resolves.toHaveTextContent('Sign in to comment.');
    });

    it('hands a failed read to the error dialog and shows no comments', async () => {
        const reported = reports();
        stubGlobalFetch(vi.fn<typeof fetch>((input) => Promise.resolve(
            urlOf(input) === THREAD ? json({status: 500}, 500)() : noContent()(),
        )));
        renderThread();

        await vi.waitFor(() => {
            expect(reported).toHaveLength(1);
        });

        expect(screen.queryByRole('listitem')).not.toBeInTheDocument();
    });
});
