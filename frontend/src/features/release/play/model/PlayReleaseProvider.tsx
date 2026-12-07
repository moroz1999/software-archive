import {type ReactNode, useEffect, useRef, useState} from 'react';
import {useMutation, useQuery, useQueryClient} from '@tanstack/react-query';
import {useTranslation} from 'react-i18next';
import {fetchReleaseFileContent, type ReleaseLaunch, screenshotsQuery, SOFTWARE_QUERY_KEY, uploadScreenshots} from '@/entities/software';
import {businessErrorMessage, businessErrorOf, NotFoundError} from '@/shared/api';
import {useToast} from '@/shared/ui/toast';
import {screenshotMessages} from '../config/messages';
import {EMULATORS, type Monitor} from '../lib/emulators';
import {PlayReleaseContext, type PlayReleaseState} from './play-release-context';

export interface PlayReleaseProviderProps {
    readonly softwareId: string;
    readonly releaseId: string;
    readonly machine: ReleaseLaunch['machine'];
    readonly file: ReleaseLaunch['files'][number];
    /** The gallery a native screenshot taken in the emulator goes to; none for whoever may not change it. */
    readonly screenshotsOf?: 'software' | 'release' | undefined;
    readonly children: ReactNode;
}

/** A native screenshot as the page of the emulator hands it over: the extension of its format and its bytes. */
interface NativeScreenshot {
    readonly extension: string;
    readonly bytes: Uint8Array<ArrayBuffer>;
}

type EmulatorState = 'starting' | 'started' | 'failed';

/** What the page of the emulator says of itself; undefined for anything else. */
function emulatorStateOf(data: unknown): EmulatorState | undefined {
    if (typeof data !== 'object' || data === null || !('emulator' in data)) {
        return undefined;
    }
    return data.emulator === 'started' || data.emulator === 'failed' ? data.emulator : undefined;
}

/** The native screenshot the page of the emulator hands over; undefined for anything else. */
function screenshotOf(data: unknown): NativeScreenshot | undefined {
    if (typeof data !== 'object' || data === null || !('screenshot' in data)) {
        return undefined;
    }
    const {screenshot} = data;
    if (typeof screenshot !== 'object' || screenshot === null || !('extension' in screenshot) || !('bytes' in screenshot)) {
        return undefined;
    }
    const {extension, bytes} = screenshot;
    return typeof extension === 'string' && bytes instanceof Uint8Array && bytes.buffer instanceof ArrayBuffer
        ? {extension, bytes: new Uint8Array(bytes.buffer, bytes.byteOffset, bytes.byteLength)}
        : undefined;
}

/** The program the release is started with, without the extension of its file. */
function baseName(name: string): string {
    const dot = name.lastIndexOf('.');
    return dot > 0 ? name.slice(0, dot) : name;
}

/** Loads the file that starts the release with the files beside it that it may load, and runs it in the emulator, as long as it is mounted. */
export function PlayReleaseProvider({softwareId, releaseId, machine, file, screenshotsOf, children}: PlayReleaseProviderProps) {
    const {t} = useTranslation();
    const toast = useToast();
    const queryClient = useQueryClient();
    const frame = useRef<HTMLIFrameElement>(null);
    const [run, setRun] = useState(0);
    const [state, setState] = useState<EmulatorState>('starting');
    const [monitor, setMonitor] = useState<Monitor>('colour');
    // The monitor the next page starts with; the running one is told of a change and goes on.
    const startMonitor = useRef<Monitor>(monitor);
    const emulator = EMULATORS[machine];
    // Not kept once the window is closed, and a file gone meanwhile concerns the window, not the page around it.
    const {data, error} = useQuery({
        queryKey: ['release-program', softwareId, releaseId, file.id],
        queryFn: async ({signal}) => Promise.all([file, ...file.companions].map(async ({id, name}) => ({name, content: await fetchReleaseFileContent(softwareId, releaseId, id, signal)}))),
        staleTime: Infinity,
        gcTime: 0,
        throwOnError: false,
    });

    // Every run is a page of its own, mounted with the program loaded.
    useEffect(() => {
        if (data === undefined || frame.current === null) {
            return undefined;
        }
        const files = data.map(({name, content}) => ({name, address: URL.createObjectURL(content)}));
        const [program, ...companions] = files;
        if (program !== undefined) {
            frame.current.src = emulator.address(machine, program, companions, startMonitor.current);
        }
        return () => {
            files.forEach(({address}) => {
                URL.revokeObjectURL(address);
            });
        };
    }, [data, run, machine, emulator]);

    // A screenshot is stored in the gallery of the page the release is played from, after those there are.
    const galleryRelease = screenshotsOf === 'release' ? releaseId : null;
    const storeScreenshot = useMutation({
        mutationFn: (screenshot: File) => uploadScreenshots(softwareId, galleryRelease, [screenshot]),
        onSuccess: async () => {
            toast.show(t('release.screenshot.saved'));
            await queryClient.invalidateQueries({queryKey: screenshotsQuery(softwareId, galleryRelease).queryKey, exact: true});
            await queryClient.invalidateQueries({queryKey: SOFTWARE_QUERY_KEY, refetchType: 'none'});
        },
        onError: (error) => {
            const refusal = businessErrorOf(error);
            if (refusal !== undefined) {
                toast.show(businessErrorMessage(refusal, screenshotMessages(t)), 'error');
            }
        },
    });
    const {mutate: store} = storeScreenshot;
    useEffect(() => {
        if (screenshotsOf === undefined) {
            return undefined;
        }
        const onMessage = (event: MessageEvent<unknown>) => {
            const screenshot = screenshotOf(event.data);
            if (screenshot !== undefined && event.origin === window.location.origin && event.source === frame.current?.contentWindow) {
                store(new File([screenshot.bytes], `${baseName(file.name)}.${screenshot.extension}`));
            }
        };
        window.addEventListener('message', onMessage);
        return () => {
            window.removeEventListener('message', onMessage);
        };
    }, [screenshotsOf, file.name, store]);

    useEffect(() => {
        const onMessage = (event: MessageEvent<unknown>) => {
            const said = emulatorStateOf(event.data);
            if (said !== undefined && event.origin === window.location.origin && event.source === frame.current?.contentWindow) {
                setState(said);
            }
        };
        window.addEventListener('message', onMessage);
        return () => {
            window.removeEventListener('message', onMessage);
        };
    }, []);

    const failed = state === 'failed' ? 'failed' : undefined;
    const value: PlayReleaseState = {
        emulator,
        loaded: data !== undefined,
        run,
        frame,
        starting: error === null && state === 'starting',
        problem: error instanceof NotFoundError ? 'fileGone' : failed,
        restart: () => {
            setState('starting');
            setRun((current) => current + 1);
        },
        monitor,
        switchMonitor: () => {
            const next = monitor === 'colour' ? 'mono' : 'colour';
            setMonitor(next);
            startMonitor.current = next;
            frame.current?.contentWindow?.postMessage({monitor: next}, window.location.origin);
            frame.current?.focus();
        },
        goFullScreen: () => {
            // A browser that refuses leaves the window as it is.
            frame.current?.requestFullscreen().catch(() => undefined);
            frame.current?.focus();
        },
    };

    return <PlayReleaseContext value={value}>{children}</PlayReleaseContext>;
}
