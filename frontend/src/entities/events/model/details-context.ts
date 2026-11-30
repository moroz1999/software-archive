import type {UseQueryResult} from '@tanstack/react-query';
import {createRequiredContext} from '@/shared/lib/context';
import type {CompoDetails, CompoEntryPage, CompoResults, EventDetails, SoftwareCompoEntries} from './event';

/** The details query of the event, for the blocks inside an EventDetailsProvider. */
export const [EventDetailsContext, useEventDetails] = createRequiredContext<UseQueryResult<EventDetails>>('EventDetails');

/** The details query of the compo, for the blocks inside a CompoDetailsProvider. */
export const [CompoDetailsContext, useCompoDetails] = createRequiredContext<UseQueryResult<CompoDetails>>('CompoDetails');

/** The competition results of a work, for the block inside a SoftwareCompoEntriesProvider. */
export const [SoftwareCompoEntriesContext, useSoftwareCompoEntries] = createRequiredContext<UseQueryResult<readonly SoftwareCompoEntries[]>>('SoftwareCompoEntries');

/** The compos of the event with their works, for the block inside an EventCompoResultsProvider. */
export const [EventCompoResultsContext, useEventCompoResults] = createRequiredContext<UseQueryResult<readonly CompoResults[]>>('EventCompoResults');

export interface CompoEntriesState {
    readonly page: number;
    readonly entries: UseQueryResult<CompoEntryPage>;
    /** Another page has been loading over the shown one for a while: the pages are locked. */
    readonly changing: boolean;
}

/** A page of the entries of the compo, for the block inside a CompoEntriesProvider. */
export const [CompoEntriesContext, useCompoEntries] = createRequiredContext<CompoEntriesState>('CompoEntries');
