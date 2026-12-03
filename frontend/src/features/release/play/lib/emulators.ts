import type {ReleaseLaunch} from '@/entities/software';

/** What the picture is shown on; a program drawn for one looks wrong on the other. */
export type Monitor = 'colour' | 'mono';

/** A file held by this page: the address of its bytes and its name in the release. */
export interface LoadedFile {
    readonly address: string;
    readonly name: string;
}

export interface Emulator {
    readonly name: string;
    readonly homepage: string;
    /** The picture can be switched between a colour and a black-and-white monitor. */
    readonly monitors: boolean;
    /** Its page started as the machine with the program and the files beside it. */
    readonly address: (machine: string, program: LoadedFile, companions: readonly LoadedFile[], monitor: Monitor) => string;
}

/**
 * Emu80 tells the kind of a program by the extension its address ends with, and the address of a file held by this page
 * has none: it is put into the fragment, which finds the same file.
 */
const EMU80: Emulator = {
    name: 'Emu80',
    homepage: 'https://github.com/vpyk/emu80v4',
    monitors: false,
    address: (machine, program) => {
        const extension = program.name.slice(program.name.lastIndexOf('.') + 1).toLowerCase();
        return `/emu80/frame.html?${new URLSearchParams({platform: machine, run: `${program.address}#program.${extension}`}).toString()}`;
    },
};

/** A program of the BK asks for other files by their names, so each file goes under its own. */
const BK: Emulator = {
    name: 'BK Emulator',
    homepage: 'https://github.com/kalininskiy/bk-catalog/tree/main/emulator',
    monitors: true,
    address: (machine, program, companions, monitor) => {
        const named = (file: LoadedFile) => `${file.address}#${encodeURIComponent(file.name)}`;
        const query = new URLSearchParams({platform: machine, run: named(program), monitor});
        companions.forEach((file) => {
            query.append('with', named(file));
        });
        return `/bk/frame.html?${query.toString()}`;
    },
};

export const EMULATORS: Readonly<Record<ReleaseLaunch['machine'], Emulator>> = {
    'vector': EMU80,
    'vector.z80': EMU80,
    'bk0010': BK,
    'bk0010.basic': BK,
    'bk0010.focal': BK,
    'bk0010.smk512': BK,
    'bk0011m': BK,
    'bk0011m.smk512': BK,
    'azbk': BK,
};
