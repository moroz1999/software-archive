import {dayText} from '@/shared/lib/i18n';
import type {EventDates} from '../model/event';

/**
 * The dates of an event as precisely as the sources give them: two days, one day, a year with or without the day
 * it ended; null when nothing is known.
 */
export function eventDatesText({startDate, endDate, year}: EventDates, language: string): string | null {
    const end = endDate === null ? null : dayText(endDate, language);
    if (startDate !== null) {
        const start = dayText(startDate, language);
        return end === null || endDate === startDate ? start : `${start} – ${end}`;
    }
    if (year !== null) {
        return end === null ? String(year) : `${String(year)} – ${end}`;
    }
    return end;
}
