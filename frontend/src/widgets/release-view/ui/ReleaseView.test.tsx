import {afterEach, describe, expect, it, vi} from 'vitest';
import {screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {MemoryRouter} from 'react-router';
import {CurrentUserProvider} from '@/entities/users';
import {subscribeSystemErrors, type SystemErrorReport} from '@/shared/api';
import {breadcrumbSteps, json, noContent, renderWithQueries, stubFetchRoutes} from '@/shared/lib/test';
import {ReleaseView} from './ReleaseView';

const ID = '00000000-0000-0000-0001-000000000001';
const RELEASE = '00000000-0000-0000-0007-000000000001';
const ELITE = {
    id: ID,
    title: 'Elite',
    description: null,
    releaseDate: null,
    platform: {code: 'vector', name: 'Vector'},
    hardware: [],
    categories: [],
    credits: [],
    sources: [], links: [], preservation: 'unknown', instructions: null, lineage: {kind: null, reliability: null, rework: [], source: null}, compilationItems: [], compilations: [],
    origins: [], added: {by: 'Admin', at: '2026-01-01T00:00:00Z'},
    canChange: false,
};
const AY_MOD = {
    id: RELEASE,
    title: 'Elite AY',
    version: null,
    type: 'mod',
    releaseDate: null,
    description: null,
    hardware: [],
    screenshots: [],
    archive: null,
    launch: null,
    credits: [],
    added: {by: 'Zork', at: '2026-03-04T05:06:07Z'},
    canChange: false,
};

const AUTHOR = '00000000-0000-0000-0009-000000000002';
const GROUP = '00000000-0000-0000-0010-000000000002';
const LABEL = '00000000-0000-0000-0004-000000000002';

const FIRST_SHOT = {id: '00000000-0000-0000-0055-000000000001', url: '/api/screenshots/00000000-0000-0000-0055-000000000001'};
/** What every view of a release asks besides the release: who reads it, and its discussion, empty. */
const AROUND: readonly (readonly [string, () => Response])[] = [
    ['/api/auth/me', noContent()],
    [`/api/releases/${RELEASE}/comments`, json([])],
    [`/api/journal/release/${RELEASE}`, json([])],
];
const SECOND_SHOT = {id: '00000000-0000-0000-0055-000000000002', url: '/api/screenshots/00000000-0000-0000-0055-000000000002'};

const TEXT_FILE = '00000000-0000-0000-00f2-000000000003';
const ROM_FILE = '00000000-0000-0000-00f2-000000000005';
/** A release file holding a folder with a text, a program and a file without an extension. */
const BUNDLE = {
    id: '00000000-0000-0000-00f2-000000000001', name: 'bundle.zip', size: 1536, directory: false, executable: false, unreadable: false,
    children: [
        {
            id: '00000000-0000-0000-00f2-000000000002', name: 'docs', size: null, directory: true, executable: false, unreadable: false,
            children: [{id: TEXT_FILE, name: 'readme.txt', size: 7, directory: false, executable: false, unreadable: false, children: []}],
        },
        {id: ROM_FILE, name: 'ELITE.ROM', size: 1024, directory: false, executable: true, unreadable: false, children: []},
        {id: '00000000-0000-0000-00f2-000000000006', name: 'LOADER', size: 12, directory: false, executable: false, unreadable: false, children: []},
    ],
};

/** The release with a file, its parsed tree and whatever else the test asks. */
function stubFiles(root: object, ...more: (readonly [string, () => Response])[]) {
    stubFetchRoutes(new Map([...AROUND,
        [`/api/software/${ID}`, json(ELITE)],
        [`/api/software/${ID}/releases`, json([{
            ...AY_MOD,
            archive: {fileName: 'bundle.zip', size: 1536, url: `/api/software/${ID}/releases/${RELEASE}/archive`},
        }])],
        [`/api/software/${ID}/releases/${RELEASE}/files`, json({root})],
        [`/api/software/${ID}/releases/${RELEASE}/screenshots`, json([])],
        ...more,
    ]));
}

/** The row of the table that shows the file of this name. */
function row(table: HTMLElement, name: string): HTMLElement {
    const found = within(table).getAllByRole('row').find((item) => within(item).queryAllByRole('cell')[0]?.textContent.includes(name) === true);
    if (found === undefined) {
        throw new Error(`No row of ${name}`);
    }
    return found;
}

/** What the name, size and type cells of a file say. */
function cells(table: HTMLElement, name: string): readonly string[] {
    return within(row(table, name)).getAllByRole('cell').slice(0, 3).map((cell) => cell.textContent);
}

function renderView(release: object) {
    stubFetchRoutes(new Map([...AROUND, 
        [`/api/software/${ID}`, json(ELITE)],
        [`/api/software/${ID}/releases`, json([release])],
        [`/api/software/${ID}/releases/${RELEASE}/screenshots`, json([])],
    ]));
    renderWithQueries(<CurrentUserProvider><MemoryRouter><ReleaseView softwareId={ID} releaseId={RELEASE}/></MemoryRouter></CurrentUserProvider>);
}

describe(ReleaseView, () => {
    afterEach(() => {
        vi.unstubAllGlobals();
    });

    it('holds the place of the whole page until the release arrives', async () => {
        renderView(AY_MOD);

        const skeleton = screen.getByTestId('release-view-skeleton');

        expect(['software-screenshots-skeleton', 'comments-skeleton'].map((block) => within(skeleton).queryByTestId(block) !== null)).toStrictEqual([true, true]);
        expect(screen.getByTestId('breadcrumbs-skeleton')).toBeInTheDocument();
        await expect(screen.findByRole('heading', {level: 1, name: 'Elite AY'})).resolves.toBeInTheDocument();
    });

    it('moves a screenshot of the release for whoever may change it, by sending every screenshot in the new order', async () => {
        const of = `/api/software/${ID}/releases/${RELEASE}/screenshots`;
        let shown = [FIRST_SHOT, SECOND_SHOT];
        const fetchMock = stubFetchRoutes(new Map([...AROUND, 
            [`/api/software/${ID}`, json(ELITE)],
            [`/api/software/${ID}/releases`, json([{...AY_MOD, canChange: true}])],
            [of, () => json(shown)()],
            [`${of}/order`, () => {
                shown = [SECOND_SHOT, FIRST_SHOT];
                return noContent()();
            }],
        ]));
        renderWithQueries(<CurrentUserProvider><MemoryRouter><ReleaseView softwareId={ID} releaseId={RELEASE}/></MemoryRouter></CurrentUserProvider>);

        const screenshots = await screen.findByRole('region', {name: 'Screenshots'});

        await expect(within(screenshots).findByRole('button', {name: 'Move screenshot 2 right'})).resolves.toBeDisabled();

        await userEvent.click(within(screenshots).getByRole('button', {name: 'Move screenshot 2 left'}));

        await waitFor(() => {
            expect(within(screenshots).getAllByRole('img', {hidden: true}).map((picture) => picture.getAttribute('src'))).toStrictEqual([SECOND_SHOT.url, FIRST_SHOT.url]);
        });

        const put = fetchMock.mock.calls.find(([url]) => url === `${of}/order`);

        expect(put?.[1]?.method).toBe('PUT');
        expect(put?.[1]?.body).toBe(JSON.stringify({order: [SECOND_SHOT.id, FIRST_SHOT.id]}));
    });

    it('offers no moving of the screenshots of a release to whoever may not change it', async () => {
        stubFetchRoutes(new Map([...AROUND, 
            [`/api/software/${ID}`, json(ELITE)],
            [`/api/software/${ID}/releases`, json([AY_MOD])],
            [`/api/software/${ID}/releases/${RELEASE}/screenshots`, json([FIRST_SHOT, SECOND_SHOT])],
        ]));
        renderWithQueries(<CurrentUserProvider><MemoryRouter><ReleaseView softwareId={ID} releaseId={RELEASE}/></MemoryRouter></CurrentUserProvider>);

        const screenshots = await screen.findByRole('region', {name: 'Screenshots'});
        await within(screenshots).findAllByRole('button', {name: /^Screenshot \d of 2$/u});

        expect(within(screenshots).queryByRole('button', {name: /^Move screenshot/u})).not.toBeInTheDocument();
    });

    it('offers to play a release that can be started', async () => {
        renderView({...AY_MOD, archive: {fileName: 'elite.zip', size: 1536, url: '/elite.zip'}, launch: {machine: 'vector', files: [{id: '00000000-0000-0000-000f-000000000001', name: 'elite.rom'}]}});

        await expect(screen.findByRole('button', {name: 'Play Elite AY'})).resolves.toBeInTheDocument();
    });

    it('offers no playing of a release that cannot be started', async () => {
        renderView(AY_MOD);
        await screen.findByRole('heading', {name: 'Elite AY'});

        expect(screen.queryByRole('button', {name: 'Play Elite AY'})).not.toBeInTheDocument();
    });

    it('shows who is credited on the release with their roles, leading to their pages', async () => {
        renderView({
            ...AY_MOD,
            credits: [
                {id: AUTHOR, ownerId: AUTHOR, type: 'author', title: 'Jane Doe', roles: ['intro_music', 'unknown']},
                {id: LABEL, ownerId: GROUP, type: 'group-label', title: 'CRW — Crew', roles: ['release']},
                {id: GROUP, ownerId: GROUP, type: 'group', title: 'Crew', roles: ['unknown']},
            ],
        });

        const credits = await screen.findByRole('list', {name: 'Credits'});

        expect(within(credits).getByRole('link', {name: 'Jane Doe'})).toHaveAttribute('href', `/authors/${AUTHOR}`);
        expect(within(credits).getByRole('link', {name: 'CRW — Crew'})).toHaveAttribute('href', `/labels/${LABEL}`);
        expect(within(credits).getByRole('link', {name: 'Crew'})).toHaveAttribute('href', `/groups/${GROUP}`);
        expect(credits).toHaveTextContent(/Jane Doe\s*Intro music\s*CRW — Crew\s*Release\s*Crew/u);
        expect(credits).not.toHaveTextContent('Unknown');
    });

    it('leaves out the credits of a release nobody is credited on', async () => {
        renderView({...AY_MOD, credits: []});

        await expect(screen.findByRole('heading', {level: 1, name: 'Elite AY'})).resolves.toBeInTheDocument();
        expect(screen.queryByRole('list', {name: 'Credits'})).not.toBeInTheDocument();
    });

    it('shows who touched the release, when and how, the latest first', async () => {
        stubFetchRoutes(new Map([...AROUND,
            [`/api/software/${ID}`, json(ELITE)],
            [`/api/software/${ID}/releases`, json([AY_MOD])],
            [`/api/software/${ID}/releases/${RELEASE}/screenshots`, json([])],
            [`/api/journal/release/${RELEASE}`, json([
                {at: '2026-12-03T10:00:00Z', user: 'Zork', action: 'pictures.add'},
                {at: '2026-03-04T05:06:07Z', user: null, action: 'release.create'},
            ])],
        ]));
        renderWithQueries(<CurrentUserProvider><MemoryRouter><ReleaseView softwareId={ID} releaseId={RELEASE}/></MemoryRouter></CurrentUserProvider>);

        const history = await screen.findByRole('region', {name: 'History'});

        await waitFor(() => {
            expect(within(history).getAllByRole('listitem').map((item) => item.textContent.replaceAll(/\s+/gu, ' ').trim()))
                .toStrictEqual(['3 December 2026 Zork Added pictures', '4 March 2026 Added the release']);
        });
    });

    it('tells who added the release and when', async () => {
        renderView(AY_MOD);

        await expect(screen.findByText('Added by Zork on 4 March 2026')).resolves.toBeInTheDocument();
    });

    it('names the browser tab after the release and the platform of its software', async () => {
        renderView(AY_MOD);

        await expect(screen.findByRole('heading', {level: 1, name: 'Elite AY'})).resolves.toBeInTheDocument();
        expect(document.title).toBe('Elite AY (Vector) — Ретротека');
    });

    it('leads back from the release to its software and on through the catalog', async () => {
        renderView(AY_MOD);

        await screen.findByRole('heading', {level: 1, name: 'Elite AY'});

        expect(breadcrumbSteps()).toStrictEqual([['Software', '/software'], ['Elite', `/software/${ID}`], ['Elite AY', null]]);
    });

    it('tells only when the release was added once the account of whoever added it is gone', async () => {
        renderView({...AY_MOD, added: {by: null, at: '2026-03-04T05:06:07Z'}});

        await expect(screen.findByText('Added on 4 March 2026')).resolves.toBeInTheDocument();
    });

    it('names the columns of the files of the release file and counts them', async () => {
        stubFiles(BUNDLE);
        renderWithQueries(<CurrentUserProvider><MemoryRouter><ReleaseView softwareId={ID} releaseId={RELEASE}/></MemoryRouter></CurrentUserProvider>);

        const table = await screen.findByRole('table', {name: 'File structure'});

        expect(within(table).getAllByRole('columnheader').map((header) => header.textContent)).toStrictEqual(['Name', 'Size', 'Type', '']);
        expect(screen.getByText('5 files')).toBeInTheDocument();
    });

    it('shows every file of the release file at once in a table with its size and type, and marks executables', async () => {
        stubFiles(BUNDLE);
        renderWithQueries(<CurrentUserProvider><MemoryRouter><ReleaseView softwareId={ID} releaseId={RELEASE}/></MemoryRouter></CurrentUserProvider>);

        const table = await screen.findByRole('table', {name: 'File structure'});

        expect(cells(table, 'bundle.zip')).toStrictEqual(['bundle.zip', '1.5 KB', 'Archive']);
        expect(cells(table, 'docs')).toStrictEqual(['docs', '', 'Folder']);
        expect(cells(table, 'readme.txt')).toStrictEqual(['readme.txt', '7 B', 'TXT']);
        expect(cells(table, 'ELITE.ROM')).toStrictEqual(['ELITE.ROMExecutable', '1 KB', 'ROM']);
        expect(cells(table, 'LOADER')).toStrictEqual(['LOADER', '12 B', '']);
    });

    it('offers to download every file of the release file, but no folder', async () => {
        stubFiles(BUNDLE);
        renderWithQueries(<CurrentUserProvider><MemoryRouter><ReleaseView softwareId={ID} releaseId={RELEASE}/></MemoryRouter></CurrentUserProvider>);

        const table = await screen.findByRole('table', {name: 'File structure'});

        expect(within(row(table, 'ELITE.ROM')).getByRole('link', {name: 'Download'})).toHaveAttribute('href', `/api/software/${ID}/releases/${RELEASE}/files/${ROM_FILE}/content`);
        expect(within(row(table, 'docs')).queryByRole('link', {name: 'Download'})).not.toBeInTheDocument();
    });

    it('shows a text file of the release as it is in a dialog, and offers no view of other files', async () => {
        stubFiles(BUNDLE, [`/api/software/${ID}/releases/${RELEASE}/files/${TEXT_FILE}/content`, () => new Response('Read me\nPress any key', {status: 200, headers: {'Content-Type': 'application/octet-stream'}})]);
        renderWithQueries(<CurrentUserProvider><MemoryRouter><ReleaseView softwareId={ID} releaseId={RELEASE}/></MemoryRouter></CurrentUserProvider>);

        const table = await screen.findByRole('table', {name: 'File structure'});

        expect(within(row(table, 'ELITE.ROM')).queryByRole('button', {name: 'View'})).not.toBeInTheDocument();

        await userEvent.click(within(row(table, 'readme.txt')).getByRole('button', {name: 'View'}));

        const dialog = await screen.findByRole('dialog', {name: 'readme.txt'});

        await expect(within(dialog).findByText(/Press any key/u)).resolves.toBeInTheDocument();
    });

    it('hands a failure to load a text file to the error dialog', async () => {
        const reports: SystemErrorReport[] = [];
        const unsubscribe = subscribeSystemErrors((report) => {
            reports.push(report);
        });
        stubFiles(BUNDLE, [`/api/software/${ID}/releases/${RELEASE}/files/${TEXT_FILE}/content`, json({status: 500}, 500)]);

        try {
            renderWithQueries(<CurrentUserProvider><MemoryRouter><ReleaseView softwareId={ID} releaseId={RELEASE}/></MemoryRouter></CurrentUserProvider>);
            const table = await screen.findByRole('table', {name: 'File structure'});

            await userEvent.click(within(row(table, 'readme.txt')).getByRole('button', {name: 'View'}));

            await vi.waitFor(() => {
                expect(reports).toHaveLength(1);
            });

            expect(reports[0]?.error.kind).toBe('server');
        } finally {
            unsubscribe();
        }
    });

    it('tells that a release file could not be read instead of showing its files', async () => {
        stubFetchRoutes(new Map([...AROUND, 
            [`/api/software/${ID}`, json(ELITE)],
            [`/api/software/${ID}/releases`, json([{
                ...AY_MOD,
                archive: {fileName: 'broken.zip', size: 42, url: `/api/software/${ID}/releases/${RELEASE}/archive`},
            }])],
            [`/api/software/${ID}/releases/${RELEASE}/files`, json({root: {
                id: '00000000-0000-0000-00f2-000000000001',
                name: 'broken.zip',
                size: 42,
                directory: false,
                executable: false,
                unreadable: true,
                children: [],
            }})],
            [`/api/software/${ID}/releases/${RELEASE}/screenshots`, json([])],
        ]));
        renderWithQueries(<CurrentUserProvider><MemoryRouter><ReleaseView softwareId={ID} releaseId={RELEASE}/></MemoryRouter></CurrentUserProvider>);

        await expect(screen.findByText('The file could not be read')).resolves.toBeInTheDocument();
        expect(screen.getByText('File structure')).toBeInTheDocument();
        expect(screen.queryByRole('table', {name: 'File structure'})).not.toBeInTheDocument();
    });

    it('tells that a release file waits for its structure to be parsed', async () => {
        stubFetchRoutes(new Map([...AROUND, 
            [`/api/software/${ID}`, json(ELITE)],
            [`/api/software/${ID}/releases`, json([{
                ...AY_MOD,
                archive: {fileName: 'bundle.zip', size: 42, url: `/api/software/${ID}/releases/${RELEASE}/archive`},
            }])],
            [`/api/software/${ID}/releases/${RELEASE}/files`, json({root: null})],
            [`/api/software/${ID}/releases/${RELEASE}/screenshots`, json([])],
        ]));
        renderWithQueries(<CurrentUserProvider><MemoryRouter><ReleaseView softwareId={ID} releaseId={RELEASE}/></MemoryRouter></CurrentUserProvider>);

        await expect(screen.findByText('Waiting for the structure to be parsed')).resolves.toBeInTheDocument();
        expect(screen.getByText('File structure')).toBeInTheDocument();
        expect(screen.queryByRole('button', {name: 'Parse again'})).not.toBeInTheDocument();
        expect(screen.queryByRole('table', {name: 'File structure'})).not.toBeInTheDocument();
    });

    it('parses the release file again for whoever may change the release and shows the new table', async () => {
        let parsed = false;
        stubFetchRoutes(new Map([...AROUND, 
            [`/api/software/${ID}`, json(ELITE)],
            [`/api/software/${ID}/releases`, json([{
                ...AY_MOD,
                canChange: true,
                archive: {fileName: 'bundle.zip', size: 42, url: `/api/software/${ID}/releases/${RELEASE}/archive`},
            }])],
            [`/api/software/${ID}/releases/${RELEASE}/files`, () => json({root: parsed
                ? {id: '00000000-0000-0000-00f2-000000000001', name: 'bundle.zip', size: 42, directory: false, executable: false, unreadable: false, children: []}
                : null})()],
            [`/api/software/${ID}/releases/${RELEASE}/files/reparse`, () => {
                parsed = true;
                return new Response(null, {status: 204});
            }],
            [`/api/software/${ID}/releases/${RELEASE}/screenshots`, json([])],
        ]));
        renderWithQueries(<CurrentUserProvider><MemoryRouter><ReleaseView softwareId={ID} releaseId={RELEASE}/></MemoryRouter></CurrentUserProvider>);

        await userEvent.click(await screen.findByRole('button', {name: 'Parse again'}));

        const tree = await screen.findByRole('table', {name: 'File structure'});

        expect(within(tree).getByText('bundle.zip')).toBeInTheDocument();
    });

    it('hands a release file loading error to the error dialog', async () => {
        const reports: SystemErrorReport[] = [];
        const unsubscribe = subscribeSystemErrors((report) => {
            reports.push(report);
        });
        stubFetchRoutes(new Map([...AROUND, 
            [`/api/software/${ID}`, json(ELITE)],
            [`/api/software/${ID}/releases`, json([{
                ...AY_MOD,
                archive: {fileName: 'bundle.zip', size: 42, url: `/api/software/${ID}/releases/${RELEASE}/archive`},
            }])],
            [`/api/software/${ID}/releases/${RELEASE}/files`, json({status: 500}, 500)],
            [`/api/software/${ID}/releases/${RELEASE}/screenshots`, json([])],
        ]));

        try {
            renderWithQueries(<CurrentUserProvider><MemoryRouter><ReleaseView softwareId={ID} releaseId={RELEASE}/></MemoryRouter></CurrentUserProvider>);

            await vi.waitFor(() => {
                expect(reports).toHaveLength(1);
            });

            expect(reports[0]?.error.kind).toBe('server');
            expect(screen.queryByRole('table', {name: 'File structure'})).not.toBeInTheDocument();
        } finally {
            unsubscribe();
        }
    });

    it('ends with the discussion of the release', async () => {
        stubFetchRoutes(new Map([...AROUND, 
            [`/api/software/${ID}`, json(ELITE)],
            [`/api/software/${ID}/releases`, json([AY_MOD])],
            [`/api/software/${ID}/releases/${RELEASE}/screenshots`, json([])],
            [`/api/releases/${RELEASE}/comments`, json([{
            id: '00000000-0000-0000-00cc-000000000001', author: 'Zork', postedAt: '2026-11-28T10:00:00Z', text: 'Nice one',
            mayEdit: false, mayDelete: false, replies: [],
        }])],
            ['/api/auth/me', noContent()],
        ]));
        renderWithQueries(<CurrentUserProvider><MemoryRouter><ReleaseView softwareId={ID} releaseId={RELEASE}/></MemoryRouter></CurrentUserProvider>);

        const comments = await screen.findByRole('region', {name: 'Comments'});

        await expect(within(comments).findByText('Nice one')).resolves.toBeInTheDocument();
    });
});
