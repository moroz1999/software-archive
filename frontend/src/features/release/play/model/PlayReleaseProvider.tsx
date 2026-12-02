import {type ReactNode, useEffect, useRef, useState} from 'react';
import {useQuery} from '@tanstack/react-query';
import {fetchReleaseFileContent, type ReleaseLaunch} from '@/entities/software';
import {NotFoundError} from '@/shared/api';
import {emulatorAddress} from '../lib/emulator-address';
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

/** Loads the file that starts the release and runs it in the emulator, as long as it is mounted. */
export function PlayReleaseProvider({softwareId, releaseId, machine, file, children}: PlayReleaseProviderProps) {
    const frame = useRef<HTMLIFrameElement>(null);
    const [run, setRun] = useState(0);
    const [emulator, setEmulator] = useState<EmulatorState>('starting');
    // Not kept once the window is closed, and a file gone meanwhile concerns the window, not the page around it.
    const {data, error} = useQuery({
        queryKey: ['release-program', softwareId, releaseId, file.id],
        queryFn: ({signal}) => fetchReleaseFileContent(softwareId, releaseId, file.id, signal),
        staleTime: Infinity,
        gcTime: 0,
        throwOnError: false,
    });

    // Every run is a page of its own, mounted with the program loaded.
    useEffect(() => {
        if (data === undefined || frame.current === null) {
            return undefined;
        }
        const program = URL.createObjectURL(data);
        frame.current.src = emulatorAddress(machine, program, file.name);
        return () => {
            URL.revokeObjectURL(program);
        };
    }, [data, run, machine, file.name]);

    useEffect(() => {
        const onMessage = (event: MessageEvent<unknown>) => {
            const said = emulatorStateOf(event.data);
            if (said !== undefined && event.origin === window.location.origin && event.source === frame.current?.contentWindow) {
                setEmulator(said);
            }
        };
        window.addEventListener('message', onMessage);
        return () => {
            window.removeEventListener('message', onMessage);
        };
    }, []);

    const failed = emulator === 'failed' ? 'failed' : undefined;
    const state: PlayReleaseState = {
        loaded: data !== undefined,
        run,
        frame,
        starting: error === null && emulator === 'starting',
        problem: error instanceof NotFoundError ? 'fileGone' : failed,
        restart: () => {
            setEmulator('starting');
            setRun((current) => current + 1);
        },
        goFullScreen: () => {
            // A browser that refuses leaves the window as it is.
            frame.current?.requestFullscreen().catch(() => undefined);
            frame.current?.focus();
        },
    };

    return <PlayReleaseContext value={state}>{children}</PlayReleaseContext>;
}
