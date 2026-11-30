import type {ReactNode} from 'react';
import {useQuery} from '@tanstack/react-query';
import {softwareCompoEntriesQuery} from '../api/event-queries';
import {SoftwareCompoEntriesContext} from './details-context';

export interface SoftwareCompoEntriesProviderProps {
    readonly software: string;
    /** The block is near the viewport: only then is it asked for (docs/data-loading.md). */
    readonly enabled: boolean;
    readonly children: ReactNode;
}

/** Loads the competition results of a work for the block inside. */
export function SoftwareCompoEntriesProvider({software, enabled, children}: SoftwareCompoEntriesProviderProps) {
    const query = useQuery({...softwareCompoEntriesQuery(software), enabled});
    return <SoftwareCompoEntriesContext value={query}>{children}</SoftwareCompoEntriesContext>;
}
