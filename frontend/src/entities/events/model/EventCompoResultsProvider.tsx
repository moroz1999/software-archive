import type {ReactNode} from 'react';
import {useQuery} from '@tanstack/react-query';
import {eventCompoResultsQuery} from '../api/event-queries';
import {EventCompoResultsContext} from './details-context';

/** Loads the compos of an event with their works for the block inside; takes over the call its route preloaded. */
export function EventCompoResultsProvider({event, children}: {readonly event: string; readonly children: ReactNode}) {
    const query = useQuery(eventCompoResultsQuery(event));
    return <EventCompoResultsContext value={query}>{children}</EventCompoResultsContext>;
}
