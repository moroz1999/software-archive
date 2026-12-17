import type {ReleaseFile} from '../model/release-file';

/** What a file of a release file is: a folder, a file holding others, or a file of its own. */
export type ReleaseFileKind = 'folder' | 'archive' | 'file';

/** A file of the tree as a row of a flat list: the depth tells where it lies. */
export interface ReleaseFileRow {
    readonly file: ReleaseFile;
    /** 0 for the release file itself, one more for each folder or archive it lies in. */
    readonly depth: number;
    readonly kind: ReleaseFileKind;
    /** The extension of a file in capitals, such as ROM or TXT; none for a folder, an archive or a name without one. */
    readonly extension: string | null;
}

/** Every file of the tree in its order, each before what it holds. */
export function releaseFileRows(root: ReleaseFile): readonly ReleaseFileRow[] {
    const rows: ReleaseFileRow[] = [];
    const visit = (file: ReleaseFile, depth: number) => {
        const kind = kindOf(file);
        rows.push({file, depth, kind, extension: kind === 'file' ? extensionOf(file.name) : null});
        file.children.forEach((child) => {
            visit(child, depth + 1);
        });
    };
    visit(root, 0);
    return rows;
}

function kindOf(file: ReleaseFile): ReleaseFileKind {
    if (file.directory) {
        return 'folder';
    }
    return file.children.length > 0 ? 'archive' : 'file';
}

/** The extension of a name in capitals; none when the name has no dot past its start. */
export function extensionOf(name: string): string | null {
    const dot = name.lastIndexOf('.');
    return dot > 0 && dot < name.length - 1 ? name.slice(dot + 1).toUpperCase() : null;
}
