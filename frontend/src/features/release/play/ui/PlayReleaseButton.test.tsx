import {afterEach, beforeEach, describe, expect, it, vi} from 'vitest';
import {fireEvent, screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {type components, subscribeSystemErrors, type SystemErrorReport} from '@/shared/api';
import {json, renderWithQueries, stubFetch, stubFetchRoutes} from '@/shared/lib/test';
import {ToastProvider} from '@/shared/ui/toast';
import {screenshotsQuery} from '@/entities/software';
import {PlayReleaseButton, type PlayReleaseButtonProps} from './PlayReleaseButton';

const SOFTWARE = '00000000-0000-0000-0001-000000000001';
const RELEASE = '00000000-0000-0000-0007-000000000001';
const FIRST = '00000000-0000-0000-000f-000000000001';
const SECOND = '00000000-0000-0000-000f-000000000002';
const PROGRAM = 'blob:http://localhost/program';
const ELITE = {
    id: RELEASE,
    title: 'Elite AY',
    version: null,
    type: 'mod',
    releaseDate: null,
    description: null,
    hardware: [],
    screenshots: [],
    archive: {fileName: 'elite.zip', size: 1536, url: `/api/software/${SOFTWARE}/releases/${RELEASE}/archive`},
    launch: {machine: 'vector.z80', files: [{id: FIRST, name: 'ELITE.R0M', companions: []}]},
    credits: [],
    added: {by: 'Zed', at: '2026-01-01T00:00:00Z'},
    canChange: false,
} satisfies components['schemas']['SoftwareReleaseDto'];

const OVERLAY = '00000000-0000-0000-000f-000000000003';
/** A release with several files that start it, in the order of its tree. */
const VOLLEYBALL = {
    ...ELITE,
    launch: {
        machine: 'vector',
        files: [
            {id: FIRST, name: 'voleybol [byte.mod].rom', companions: []},
            {id: SECOND, name: 'voleybol [copy].rom', companions: []},
            {id: OVERLAY, name: 'voleybol [mod].r0m', companions: []},
        ],
    },
} satisfies components['schemas']['SoftwareReleaseDto'];
/** A program of the BK that loads another file lying beside it. */
const MONTY = {
    ...ELITE,
    launch: {machine: 'bk0010', files: [{id: FIRST, name: 'MONTY #1.BIN', companions: [{id: SECOND, name: 'BA.OVL'}, {id: OVERLAY, name: 'ЧАСТЬ 2'}]}]},
} satisfies components['schemas']['SoftwareReleaseDto'];

const createObjectURL = vi.fn<typeof URL.createObjectURL>();
const revokeObjectURL = vi.fn<typeof URL.revokeObjectURL>();

function program(): Response {
    return new Response('vector program', {headers: {'Content-Type': 'application/octet-stream'}});
}

function renderButton(release: components['schemas']['SoftwareReleaseDto'] = ELITE, screenshotsOf?: PlayReleaseButtonProps['screenshotsOf']) {
    return renderWithQueries(
        <ToastProvider>
            <PlayReleaseButton softwareId={SOFTWARE} release={release} screenshotsOf={screenshotsOf}/>
        </ToastProvider>,
    );
}

async function play(): Promise<HTMLElement> {
    await userEvent.click(screen.getByRole('button', {name: 'Play Elite AY'}));
    return screen.findByRole('dialog', {name: 'Elite AY'});
}

/** The page of the emulator, as it tells the site how it is doing. */
function emulatorSays(frame: HTMLElement, state: string) {
    if (!(frame instanceof HTMLIFrameElement)) {
        throw new TypeError('The emulator is a page of its own');
    }
    fireEvent(window, new MessageEvent('message', {data: {emulator: state}, origin: window.location.origin, source: frame.contentWindow}));
}

/** The page of the emulator, as it hands over the native screenshot taken by F11. */
function emulatorTakes(frame: HTMLElement, screenshot: {readonly extension: string; readonly bytes: Uint8Array}, source: MessageEventSource | null = null) {
    if (!(frame instanceof HTMLIFrameElement)) {
        throw new TypeError('The emulator is a page of its own');
    }
    fireEvent(window, new MessageEvent('message', {data: {screenshot}, origin: window.location.origin, source: source ?? frame.contentWindow}));
}

describe(PlayReleaseButton, () => {
    beforeEach(() => {
        createObjectURL.mockReset().mockReturnValue(PROGRAM);
        revokeObjectURL.mockReset();
        vi.stubGlobal('URL', Object.assign(URL, {createObjectURL, revokeObjectURL}));
    });

    afterEach(() => {
        vi.unstubAllGlobals();
    });

    it('is not offered for a release that cannot be started', () => {
        renderButton({...ELITE, launch: null});

        expect(screen.queryByRole('button')).not.toBeInTheDocument();
    });

    it('loads nothing until it is pressed', () => {
        const fetchMock = stubFetch(program);
        renderButton();

        expect(screen.getByRole('button', {name: 'Play Elite AY'})).toBeInTheDocument();
        expect(fetchMock).not.toHaveBeenCalled();
    });

    it('starts the only file of the release on its machine in a window at once', async () => {
        const fetchMock = stubFetch(program);
        renderButton();

        const frame = await within(await play()).findByTitle('Emulator: Elite AY');

        expect(fetchMock).toHaveBeenCalledExactlyOnceWith(`/api/software/${SOFTWARE}/releases/${RELEASE}/files/${FIRST}/content`, expect.objectContaining({method: 'GET'}));

        const address = new URL(frame.getAttribute('src') ?? '', window.location.origin);

        expect(address.pathname).toBe('/emu80/frame.html');
        expect(address.searchParams.get('platform')).toBe('vector.z80');
        // The emulator tells the kind of a file by the extension its address ends with.
        expect(address.searchParams.get('run')).toBe(`${PROGRAM}#program.r0m`);
    });

    it('offers no other file when the release has one', async () => {
        stubFetch(program);
        renderButton();

        const dialog = await play();
        await within(dialog).findByTitle('Emulator: Elite AY');

        expect(within(dialog).queryByRole('button', {name: 'Choose another file'})).not.toBeInTheDocument();
    });

    describe('with several files that start it', () => {
        const content = (file: string) => `/api/software/${SOFTWARE}/releases/${RELEASE}/files/${file}/content`;

        it('lets the visitor choose one in the order of the release, loading nothing before', async () => {
            const fetchMock = stubFetch(program);
            renderButton(VOLLEYBALL);

            const dialog = await play();

            expect(within(dialog).getAllByRole('button', {name: /^Play /u}).map((button) => button.getAttribute('aria-label')))
                .toStrictEqual(['Play voleybol [byte.mod].rom', 'Play voleybol [copy].rom', 'Play voleybol [mod].r0m']);
            expect(within(dialog).queryByTitle('Emulator: Elite AY')).not.toBeInTheDocument();
            expect(fetchMock).not.toHaveBeenCalled();
        });

        it('starts the chosen file', async () => {
            const fetchMock = stubFetch(program);
            renderButton(VOLLEYBALL);
            const dialog = await play();

            await userEvent.click(within(dialog).getByRole('button', {name: 'Play voleybol [mod].r0m'}));
            const frame = await within(dialog).findByTitle('Emulator: Elite AY');

            expect(fetchMock).toHaveBeenCalledExactlyOnceWith(content(OVERLAY), expect.objectContaining({method: 'GET'}));
            expect(new URL(frame.getAttribute('src') ?? '', window.location.origin).searchParams.get('run')).toBe(`${PROGRAM}#program.r0m`);
            expect(within(dialog).queryByRole('button', {name: 'Play voleybol [byte.mod].rom'})).not.toBeInTheDocument();
        });

        it('goes back to the choice and unloads the program', async () => {
            stubFetch(program);
            renderButton(VOLLEYBALL);
            const dialog = await play();
            await userEvent.click(within(dialog).getByRole('button', {name: 'Play voleybol [copy].rom'}));
            await within(dialog).findByTitle('Emulator: Elite AY');

            await userEvent.click(within(dialog).getByRole('button', {name: 'Choose another file'}));

            expect(within(dialog).queryByTitle('Emulator: Elite AY')).not.toBeInTheDocument();
            expect(revokeObjectURL).toHaveBeenCalledExactlyOnceWith(PROGRAM);
            expect(within(dialog).getByRole('button', {name: 'Play voleybol [byte.mod].rom'})).toBeInTheDocument();
        });

        it('asks again when the window is opened anew', async () => {
            stubFetch(program);
            renderButton(VOLLEYBALL);
            const dialog = await play();
            await userEvent.click(within(dialog).getByRole('button', {name: 'Play voleybol [copy].rom'}));
            await within(dialog).findByTitle('Emulator: Elite AY');
            await userEvent.click(within(dialog).getByRole('button', {name: 'Close'}));

            const reopened = await play();

            expect(within(reopened).getByRole('button', {name: 'Play voleybol [copy].rom'})).toBeInTheDocument();
            expect(within(reopened).queryByTitle('Emulator: Elite AY')).not.toBeInTheDocument();
        });
    });

    it('tells that the emulator is loading until it has started', async () => {
        stubFetch(program);
        renderButton();

        const dialog = await play();
        const frame = await within(dialog).findByTitle('Emulator: Elite AY');

        expect(within(dialog).getByRole('status')).toBeInTheDocument();

        emulatorSays(frame, 'started');

        await waitFor(() => {
            expect(within(dialog).queryByRole('status')).not.toBeInTheDocument();
        });
    });

    it('unloads the emulator and the program when the window is closed', async () => {
        stubFetch(program);
        renderButton();
        const dialog = await play();
        await within(dialog).findByTitle('Emulator: Elite AY');

        await userEvent.click(within(dialog).getByRole('button', {name: 'Close'}));

        expect(screen.queryByTitle('Emulator: Elite AY')).not.toBeInTheDocument();
        expect(revokeObjectURL).toHaveBeenCalledExactlyOnceWith(PROGRAM);
    });

    it('starts the program anew on restart', async () => {
        stubFetch(program);
        renderButton();
        const dialog = await play();
        const frame = await within(dialog).findByTitle('Emulator: Elite AY');
        emulatorSays(frame, 'started');

        await userEvent.click(within(dialog).getByRole('button', {name: 'Restart'}));

        expect(within(dialog).getByTitle('Emulator: Elite AY')).not.toBe(frame);
    });

    it('goes full screen', async () => {
        const requestFullscreen = vi.fn<() => Promise<void>>(() => Promise.resolve());
        stubFetch(program);
        renderButton();
        const dialog = await play();
        const frame = await within(dialog).findByTitle('Emulator: Elite AY');
        Object.assign(frame, {requestFullscreen});

        await userEvent.click(within(dialog).getByRole('button', {name: 'Full screen'}));

        expect(requestFullscreen).toHaveBeenCalledExactlyOnceWith();
    });

    it('tells in the window that the file is not in the release any more', async () => {
        stubFetch(json({status: 404, code: 'release.file-not-found'}, 404));
        renderButton();

        const dialog = await play();

        await expect(within(dialog).findByText('The file is not in the release any more. Reload the page and try again.')).resolves.toBeInTheDocument();
        expect(within(dialog).queryByTitle('Emulator: Elite AY')).not.toBeInTheDocument();
    });

    it('reports a failure of the server to the error dialog', async () => {
        const reports: SystemErrorReport[] = [];
        const unsubscribe = subscribeSystemErrors((report) => {
            reports.push(report);
        });
        stubFetch(json({status: 500}, 500));
        renderButton();

        await play();

        await waitFor(() => {
            expect(reports.map(({error}) => error.kind)).toStrictEqual(['server']);
        });

        unsubscribe();
    });

    it('tells in the window that the emulator could not start', async () => {
        stubFetch(program);
        renderButton();
        const dialog = await play();
        const frame = await within(dialog).findByTitle('Emulator: Elite AY');

        emulatorSays(frame, 'failed');

        await expect(within(dialog).findByText('The emulator could not start. Reload the page and try again.')).resolves.toBeInTheDocument();
    });

    it('listens to its emulator alone', async () => {
        stubFetch(program);
        renderButton();
        const dialog = await play();
        await within(dialog).findByTitle('Emulator: Elite AY');

        fireEvent(window, new MessageEvent('message', {data: {emulator: 'failed'}, origin: 'https://example.org', source: window}));

        expect(within(dialog).queryByText(/could not start/u)).not.toBeInTheDocument();
        expect(within(dialog).getByRole('status')).toBeInTheDocument();
    });

    it('names the emulator and leads to its site', async () => {
        stubFetch(program);
        renderButton();

        expect(within(await play()).getByRole('link', {name: 'Emu80'})).toHaveAttribute('href', 'https://github.com/vpyk/emu80v4');
    });

    it('offers no choice of the monitor for a machine without it', async () => {
        stubFetch(program);
        renderButton();

        expect(within(await play()).queryByRole('button', {name: 'Black and white'})).not.toBeInTheDocument();
    });

    describe('of the Agat', () => {
        const KARATEKA = {
            ...ELITE,
            launch: {machine: 'agat-9', files: [{id: FIRST, name: 'КАРАТЭКА #1.DSK', companions: []}]},
        } satisfies components['schemas']['SoftwareReleaseDto'];

        it('starts in its own emulator with the floppy disk under its name', async () => {
            stubFetch(program);
            renderButton(KARATEKA);

            const frame = await within(await play()).findByTitle('Emulator: Elite AY');
            const address = new URL(frame.getAttribute('src') ?? '', window.location.origin);
            const [disk, name] = (address.searchParams.get('run') ?? '').split('#');

            expect(address.pathname).toBe('/ecat/frame.html');
            expect(address.searchParams.get('platform')).toBe('agat-9');
            expect(disk).toBe(PROGRAM);
            expect(decodeURIComponent(name ?? '')).toBe('КАРАТЭКА #1.DSK');
        });

        it('names its emulator and leads to its site', async () => {
            stubFetch(program);
            renderButton(KARATEKA);

            expect(within(await play()).getByRole('link', {name: 'eCat'})).toHaveAttribute('href', 'https://github.com/Ptr314/ecat3');
        });

        it('makes room for whole multiples of the picture in points of the screen, also after a zoom', async () => {
            const setProperty = vi.spyOn(CSSStyleDeclaration.prototype, 'setProperty');
            vi.stubGlobal('devicePixelRatio', 2);
            stubFetch(program);
            renderButton(KARATEKA);
            await play();

            expect(setProperty).toHaveBeenLastCalledWith('--emulator-picture-ratio', '1.09375');
            expect(setProperty).toHaveBeenCalledWith('--emulator-picture-width', '280px');

            vi.stubGlobal('devicePixelRatio', 1);
            fireEvent(window, new Event('resize'));

            expect(setProperty).toHaveBeenCalledWith('--emulator-picture-width', '560px');

            setProperty.mockRestore();
        });
    });

    describe('of the BK', () => {
        const content = (file: string) => `/api/software/${SOFTWARE}/releases/${RELEASE}/files/${file}/content`;

        beforeEach(() => {
            let loaded = 0;
            createObjectURL.mockImplementation(() => {
                loaded += 1;
                return `${PROGRAM}-${String(loaded)}`;
            });
        });

        it('starts in its own emulator with the files the program may load, under their names', async () => {
            const fetchMock = stubFetchRoutes(new Map([FIRST, SECOND, OVERLAY].map((file) => [content(file), program])));
            renderButton(MONTY);

            const dialog = await play();
            const frame = await within(dialog).findByTitle('Emulator: Elite AY');

            expect(fetchMock).toHaveBeenCalledTimes(3);

            const address = new URL(frame.getAttribute('src') ?? '', window.location.origin);
            const named = [address.searchParams.get('run') ?? '', ...address.searchParams.getAll('with')].map((file) => file.split('#'));

            expect(address.pathname).toBe('/bk/frame.html');
            expect(address.searchParams.get('platform')).toBe('bk0010');
            expect(named.map(([, name]) => decodeURIComponent(name ?? ''))).toStrictEqual(['MONTY #1.BIN', 'BA.OVL', 'ЧАСТЬ 2']);
            expect(new Set(named.map(([file]) => file)).size).toBe(3);
        });

        it('names its emulator and leads to its site', async () => {
            stubFetchRoutes(new Map([FIRST, SECOND, OVERLAY].map((file) => [content(file), program])));
            renderButton(MONTY);

            expect(within(await play()).getByRole('link', {name: 'BK Emulator'})).toHaveAttribute('href', 'https://github.com/kalininskiy/bk-catalog/tree/main/emulator');
        });

        it('unloads every file when the window is closed', async () => {
            stubFetchRoutes(new Map([FIRST, SECOND, OVERLAY].map((file) => [content(file), program])));
            renderButton(MONTY);
            const dialog = await play();
            await within(dialog).findByTitle('Emulator: Elite AY');

            await userEvent.click(within(dialog).getByRole('button', {name: 'Close'}));

            expect(new Set(revokeObjectURL.mock.calls.flat())).toStrictEqual(new Set([`${PROGRAM}-1`, `${PROGRAM}-2`, `${PROGRAM}-3`]));
        });

        it('does not start without a file the program may load', async () => {
            stubFetchRoutes(new Map([
                [content(FIRST), program],
                [content(SECOND), json({status: 404, code: 'release.file-not-found'}, 404)],
                [content(OVERLAY), program],
            ]));
            renderButton(MONTY);

            const dialog = await play();

            await expect(within(dialog).findByText('The file is not in the release any more. Reload the page and try again.')).resolves.toBeInTheDocument();
            expect(within(dialog).queryByTitle('Emulator: Elite AY')).not.toBeInTheDocument();
        });

        it('changes the monitor while the program runs and keeps it on restart', async () => {
            stubFetchRoutes(new Map([FIRST, SECOND, OVERLAY].map((file) => [content(file), program])));
            renderButton(MONTY);
            const dialog = await play();
            const frame = await within(dialog).findByTitle<HTMLIFrameElement>('Emulator: Elite AY');
            emulatorSays(frame, 'started');
            const postMessage = vi.fn<(message: unknown, origin: string) => void>();
            Object.defineProperty(frame, 'contentWindow', {value: {postMessage, focus: vi.fn<() => void>()}});

            await userEvent.click(within(dialog).getByRole('button', {name: 'Black and white'}));

            expect(postMessage).toHaveBeenCalledExactlyOnceWith({monitor: 'mono'}, window.location.origin);
            // The program goes on: it is the same page.
            expect(within(dialog).getByTitle('Emulator: Elite AY')).toBe(frame);

            await userEvent.click(within(dialog).getByRole('button', {name: 'Restart'}));
            const restarted = within(dialog).getByTitle('Emulator: Elite AY');

            expect(new URL(restarted.getAttribute('src') ?? '', window.location.origin).searchParams.get('monitor')).toBe('mono');
            expect(within(dialog).getByRole('button', {name: 'Colour'})).toBeInTheDocument();
        });
    });

    describe('taking native screenshots', () => {
        const SCREEN = new Uint8Array([1, 2, 3, 4]);
        const SAVED = {id: '00000000-0000-0000-0055-000000000001', url: '/api/screenshots/v6c/00000000-0000-0000-0055-000000000001', format: 'v6c'} satisfies components['schemas']['ScreenshotDto'];
        const OF_SOFTWARE = `/api/software/${SOFTWARE}/screenshots`;
        const OF_RELEASE = `/api/software/${SOFTWARE}/releases/${RELEASE}/screenshots`;

        async function running(): Promise<HTMLElement> {
            const frame = await within(await play()).findByTitle('Emulator: Elite AY');
            emulatorSays(frame, 'started');
            return frame;
        }

        function sentFile(fetchMock: ReturnType<typeof stubFetch>): File | undefined {
            const body = fetchMock.mock.calls[1]?.[1]?.body;
            const file = body instanceof FormData ? body.get('files') : null;
            return file instanceof File ? file : undefined;
        }

        it('stores the screenshot among those of the software, named after the program, and says so', async () => {
            const fetchMock = stubFetch(program, json([SAVED], 201));
            const {queryClient} = renderButton(ELITE, 'software');
            const gallery = screenshotsQuery(SOFTWARE, null).queryKey;
            queryClient.setQueryData(gallery, []);

            emulatorTakes(await running(), {extension: 'v6c', bytes: SCREEN});

            await expect(screen.findByText('Screenshot saved')).resolves.toBeInTheDocument();
            expect(fetchMock.mock.calls[1]?.[0]).toBe(OF_SOFTWARE);

            const file = sentFile(fetchMock);

            expect(file?.name).toBe('ELITE.v6c');
            await expect(file?.arrayBuffer().then((bytes) => new Uint8Array(bytes))).resolves.toStrictEqual(SCREEN);
            expect(queryClient.getQueryState(gallery)?.isInvalidated).toBe(true);
        });

        it('stores the screenshot among those of the release', async () => {
            const fetchMock = stubFetch(program, json([SAVED], 201));
            renderButton(ELITE, 'release');

            emulatorTakes(await running(), {extension: 'v6c', bytes: SCREEN});

            await expect(screen.findByText('Screenshot saved')).resolves.toBeInTheDocument();
            expect(fetchMock.mock.calls[1]?.[0]).toBe(OF_RELEASE);
        });

        it('takes none for whoever may not change the screenshots', async () => {
            const fetchMock = stubFetch(program);
            renderButton();

            emulatorTakes(await running(), {extension: 'v6c', bytes: SCREEN});

            await new Promise((resolve) => {
                setTimeout(resolve, 50);
            });

            expect(fetchMock).toHaveBeenCalledExactlyOnceWith(`/api/software/${SOFTWARE}/releases/${RELEASE}/files/${FIRST}/content`, expect.objectContaining({method: 'GET'}));
            expect(screen.queryByText('Screenshot saved')).not.toBeInTheDocument();
        });

        it('takes a screenshot of its own emulator alone', async () => {
            const fetchMock = stubFetch(program, json([SAVED], 201));
            renderButton(ELITE, 'software');

            emulatorTakes(await running(), {extension: 'v6c', bytes: SCREEN}, window);

            await new Promise((resolve) => {
                setTimeout(resolve, 50);
            });

            expect(fetchMock).toHaveBeenCalledExactlyOnceWith(`/api/software/${SOFTWARE}/releases/${RELEASE}/files/${FIRST}/content`, expect.objectContaining({method: 'GET'}));
        });

        it('tells a refusal as an error', async () => {
            stubFetch(program, json({status: 403, code: 'access.denied'}, 403));
            renderButton(ELITE, 'software');

            emulatorTakes(await running(), {extension: 'v6c', bytes: SCREEN});

            await expect(screen.findByRole('alert')).resolves.toHaveTextContent('The screenshot was not saved: you may not change these screenshots.');
        });

        it('tells a screenshot the archive does not take as an error', async () => {
            stubFetch(program, json({status: 422, code: 'screenshot.format-unsupported', errors: [{field: 'files', code: 'screenshot.format-unsupported'}]}, 422));
            renderButton(ELITE, 'software');

            emulatorTakes(await running(), {extension: 'v6c', bytes: SCREEN});

            await expect(screen.findByRole('alert')).resolves.toHaveTextContent('The screenshot was not saved: the archive does not take it.');
        });

        it('reports a failure of the server to the error dialog', async () => {
            const reports: SystemErrorReport[] = [];
            const unsubscribe = subscribeSystemErrors((report) => {
                reports.push(report);
            });
            stubFetch(program, json({status: 500}, 500));
            renderButton(ELITE, 'software');

            emulatorTakes(await running(), {extension: 'v6c', bytes: SCREEN});

            await waitFor(() => {
                expect(reports.map(({error}) => error.kind)).toStrictEqual(['server']);
            });

            unsubscribe();
        });
    });
});
