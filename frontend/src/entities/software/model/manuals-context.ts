import type {UseQueryResult} from '@tanstack/react-query';
import {createRequiredContext} from '@/shared/lib/context';
import type {Manual} from './manual';

/** The manuals query of software, for the blocks inside a ManualsProvider. */
export const [ManualsContext, useManuals] = createRequiredContext<UseQueryResult<readonly Manual[]>>('Manuals');
