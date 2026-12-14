import type {UseQueryResult} from '@tanstack/react-query';
import type {Manual} from '@/entities/software';
import {createRequiredContext} from '@/shared/lib/context';

/** The manuals being changed and the changes to make (docs/domain/software.md#manuals). */
export interface EditManualsState {
    readonly query: UseQueryResult<readonly Manual[]>;
    /** Uploads the files after the manuals there are; files too large are refused before sending. */
    readonly upload: (files: readonly File[]) => void;
    /** Moves a manual a place up (-1) or down (1). */
    readonly move: (id: string, by: -1 | 1) => void;
    readonly remove: (id: string) => void;
    /** A change is running: the controls are locked. */
    readonly busy: boolean;
    /** Why the last upload or reordering failed, shown next to the manuals. */
    readonly error: string | undefined;
    /** Why the last deletion failed, shown in its confirmation. */
    readonly deleteError: string | undefined;
    /** The manual whose deletion is done, so its confirmation closes. */
    readonly deleted: string | undefined;
}

export const [EditManualsContext, useEditManuals] = createRequiredContext<EditManualsState>('EditManuals');
