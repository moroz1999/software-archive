const PAGE = '/emu80/frame.html';

/**
 * The page of the emulator started as the machine with the program. The emulator tells the kind of a program by the
 * extension its address ends with, and the address of a program held by this page has none: it is put into the fragment,
 * which finds the same program.
 */
export function emulatorAddress(machine: string, program: string, fileName: string): string {
    const extension = fileName.slice(fileName.lastIndexOf('.') + 1).toLowerCase();
    return `${PAGE}?${new URLSearchParams({platform: machine, run: `${program}#program.${extension}`}).toString()}`;
}
