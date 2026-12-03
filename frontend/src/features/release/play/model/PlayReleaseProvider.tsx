import {type ReactNode, useEffect, useRef, useState} from 'react';
import {useQuery} from '@tanstack/react-query';
import {fetchReleaseFileContent, type ReleaseLaunch} from '@/entities/software';
import {NotFoundError} from '@/shared/api';
import {EMULATORS, type Monitor} from '../lib/emulators';
import {PlayReleaseContext, type PlayReleaseState} from './play-release-context';

export interface PlayReleaseProviderProps {
    readonly softwareId: string;
    readonly releaseId: string;
    readonly machine: ReleaseLaunch['machine'];
    readonly file: ReleaseLaunch['files'][number];
    readonly children: ReactNode;
}

type EmulatorState = 'starting' | 'started' | 'failed';

/** What the page of the emulator says of itself; undefined for anything else. */
function emulatorStateOf(data: unknown): EmulatorState | undefined {
    if (typeof data !== 'object' || data === null || !('emulator' in data)) {
        return undefined;
    }
    return data.emulator === 'started' || data.emulator === 'failed' ? data.emulator : undefined;
}

/** Loads the file that starts the release with the files beside it that it may load, and runs it in the emulator, as long as it is mounted. */
export function PlayReleaseProvider({softwareId, releaseId, machine, file, children}: PlayReleaseProviderProps) {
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
