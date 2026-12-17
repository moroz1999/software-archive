import {extensionOf} from '@/entities/software';

/** Extensions of the plain texts that came with programs: notes, descriptions, read-me files. */
const TEXT_EXTENSIONS: ReadonlySet<string> = new Set(['TXT', 'NFO', 'DIZ', 'ME', '1ST', 'ASC']);

/** The file is a plain text to read as it is, told by its extension. */
export function isTextFile(name: string): boolean {
    const extension = extensionOf(name);
    return extension !== null && TEXT_EXTENSIONS.has(extension);
}
