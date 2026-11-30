import type {ReactNode} from 'react';
import {useQuery} from '@tanstack/react-query';
import {eventDetailsQuery} from '../api/event-queries';
import {EventDetailsContext} from './details-context';

export interface EventDetailsProviderProps {
    readonly id: string;
    readonly children: ReactNode;
}

/** Loads one event for the blocks inside; takes over the call its route preloaded. */
export function EventDetailsProvider({id, children}: EventDetailsProviderProps) {
    const query = useQuery(eventDetailsQuery(id));
    return <EventDetailsContext value={query}>{children}</EventDetailsContext>;
}
