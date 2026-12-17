import type {UseQueryResult} from '@tanstack/react-query';
import {createRequiredContext} from '@/shared/lib/context';

/** A text file of a release being looked at. */
export interface ViewTextFileState {
    readonly open: boolean;
    readonly show: () => void;
    readonly close: () => void;
    /** The text, asked for once the file is opened; a failure goes to the error dialog. */
    readonly text: UseQueryResult<string>;
}

export const [ViewTextFileContext, useViewTextFile] = createRequiredContext<ViewTextFileState>('ViewTextFile');
