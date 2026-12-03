import type {Ref} from 'react';
import {createRequiredContext} from '@/shared/lib/context';
import type {Emulator, Monitor} from '../lib/emulators';

export interface PlayReleaseState {
    readonly emulator: Emulator;
    /** The program is here, so the page of the emulator has something to run. */
    readonly loaded: boolean;
    /** Which start of the program this is: a restart opens the page of the emulator anew. */
    readonly run: number;
    readonly frame: Ref<HTMLIFrameElement>;
    /** The program is being loaded or the emulator has not started yet. */
    readonly starting: boolean;
    /** Why the release cannot be played. */
    readonly problem: 'fileGone' | 'failed' | undefined;
    readonly restart: () => void;
    readonly monitor: Monitor;
    /** Changes the monitor of the running program. */
    readonly switchMonitor: () => void;
    readonly goFullScreen: () => void;
}

/** A release being played, for the window inside a PlayReleaseProvider. */
export const [PlayReleaseContext, usePlayRelease] = createRequiredContext<PlayReleaseState>('PlayRelease');
