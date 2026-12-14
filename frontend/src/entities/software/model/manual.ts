import type {components} from '@/shared/api';

/** A manual of software, a file of its own, and where it is downloaded (docs/domain/software.md#manuals). */
export type Manual = components['schemas']['ManualDto'];

/** The largest manual: 100 MB. */
export const MANUAL_MAX_BYTES = 100 * 1024 * 1024;

/**
 * The files the dialog offers first, by their extensions. The archive tells a manual by its content, so the browser
 * checks only the size; a file of another name can still be dropped.
 */
export const MANUAL_EXTENSIONS = ['.txt', '.pdf', '.doc', '.docx', '.rtf', '.djvu', '.djv', '.zip', '.rar', '.7z'] as const;

/** Why a file cannot be a manual, found before it is sent: too large. */
export type ManualFileProblem = 'size';

/** What keeps the file from being a manual, checked before it is sent; null when nothing does. */
export function manualFileProblem(file: File): ManualFileProblem | null {
    return file.size > MANUAL_MAX_BYTES ? 'size' : null;
}

/** A PDF and a text are read in the browser; any other manual is downloaded. */
export function opensInBrowser(manual: Manual): boolean {
    return manual.format === 'pdf' || manual.format === 'txt';
}
