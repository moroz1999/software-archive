import {describe, expect, it} from 'vitest';
import type {ReleaseFile} from '../model/release-file';
import {extensionOf, releaseFileRows} from './release-file-rows';

function file(name: string, children: readonly ReleaseFile[] = [], directory = false): ReleaseFile {
    return {id: name, name, size: directory ? null : 1, directory, executable: false, unreadable: false, children: [...children]};
}

describe(releaseFileRows, () => {
    it('lists every file before what it holds, with how deep it lies and what it is', () => {
        const rows = releaseFileRows(file('bundle.zip', [file('docs', [file('readme.txt')], true), file('LOADER')]));

        expect(rows.map(({file: {name}, depth, kind, extension}) => [name, depth, kind, extension])).toStrictEqual([
            ['bundle.zip', 0, 'archive', null],
            ['docs', 1, 'folder', null],
            ['readme.txt', 2, 'file', 'TXT'],
            ['LOADER', 1, 'file', null],
        ]);
    });
});

describe(extensionOf, () => {
    it('takes the last extension in capitals, none for a name without one', () => {
        expect(extensionOf('game.tar.gz')).toBe('GZ');
        expect(extensionOf('.profile')).toBeNull();
        expect(extensionOf('NAME.')).toBeNull();
    });
});
