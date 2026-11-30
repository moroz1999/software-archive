import type {ReactNode} from 'react';
import {useQuery} from '@tanstack/react-query';
import {compoDetailsQuery} from '../api/event-queries';
import {CompoDetailsContext} from './details-context';

export interface CompoDetailsProviderProps {
    readonly event: string;
    readonly compo: string;
    readonly children: ReactNode;
}

/** Loads one compo of an event for the blocks inside; takes over the call its route preloaded. */
export function CompoDetailsProvider({event, compo, children}: CompoDetailsProviderProps) {
    const query = useQuery(compoDetailsQuery(event, compo));
    return <CompoDetailsContext value={query}>{children}</CompoDetailsContext>;
}
