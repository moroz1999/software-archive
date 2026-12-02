import {afterEach, beforeEach, describe, expect, it, vi} from 'vitest';
import {fireEvent, screen, waitFor, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {type components, subscribeSystemErrors, type SystemErrorReport} from '@/shared/api';
import {json, renderWithQueries, stubFetch} from '@/shared/lib/test';
import {PlayReleaseButton} from './PlayReleaseButton';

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
    launch: {machine: 'vector.z80', files: [{id: FIRST, name: 'ELITE.R0M'}, {id: SECOND, name: 'elite.fdd'}]},
    credits: [],
    added: {by: 'Zed', at: '2026-01-01T00:00:00Z'},
    canChange: false,
} satisfies components['schemas']['SoftwareReleaseDto'];

const createObjectURL = vi.fn<typeof URL.createObjectURL>();
const revokeObjectURL = vi.fn<typeof URL.revokeObjectURL>();

function program(): Response {
    return new Response('vector program', {headers: {'Content-Type': 'application/octet-stream'}});
}

function renderButton(release: components['schemas']['SoftwareReleaseDto'] = ELITE) {
    renderWithQueries(<PlayReleaseButton softwareId={SOFTWARE} release={release}/>);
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

    it('starts the first file of the release on its machine in a window', async () => {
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
});
