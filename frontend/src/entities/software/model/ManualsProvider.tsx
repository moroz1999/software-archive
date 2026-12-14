import type {ReactNode} from 'react';
import {useQuery} from '@tanstack/react-query';
import {manualsQuery} from '../api/software-queries';
import {ManualsContext} from './manuals-context';

export interface ManualsProviderProps {
    readonly softwareId: string;
    /** The block has come into view: only then are the manuals asked for (docs/data-loading.md). */
    readonly enabled: boolean;
    readonly children: ReactNode;
}

/** Loads the manuals of software for the blocks inside. */
export function ManualsProvider({softwareId, enabled, children}: ManualsProviderProps) {
    const query = useQuery({...manualsQuery(softwareId), enabled});
    return <ManualsContext value={query}>{children}</ManualsContext>;
}
