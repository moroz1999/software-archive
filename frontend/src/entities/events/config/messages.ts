import type {TFunction} from 'i18next';
import type {BusinessMessages} from '@/shared/api';
import type {TitleProblem} from '@/shared/lib/form-rules';

/** Translation keys of the format errors of a title of an event or a compo. */
export const TITLE_PROBLEM_KEYS: Readonly<Record<TitleProblem, string>> = {
    'required': 'validation.titleRequired',
    'too-long': 'validation.titleTooLong',
};

/** Texts for the business error codes every change of events and their results can receive; others fall back by status. */
export function eventChangeMessages(t: TFunction): BusinessMessages {
    return {
        '401': t('errors.business.signInRequired'),
        '403': t('events.errors.forbidden'),
        '409': t('errors.business.conflict'),
        '422': t('errors.business.refused'),
        'event.dates-reversed': t('events.validation.endBeforeStart'),
        'event.online-has-locations': t('events.errors.onlineHasLocations'),
        'event.has-compos': t('events.errors.hasCompos'),
        'compo.has-entries': t('events.errors.hasEntries'),
        'compo.entry-duplicate': t('events.errors.entryDuplicate'),
        'compo.software-unknown': t('events.errors.softwareUnknown'),
        'location.unknown': t('errors.locationUnknown'),
        'location.primary-one': t('errors.locationPrimaryOne'),
    };
}
