import type {TFunction} from 'i18next';
import type {BusinessMessages} from '@/shared/api';

/** Texts for the business error codes a change of manuals can receive; others fall back by status. */
export function manualsMessages(t: TFunction): BusinessMessages {
    return {
        '401': t('errors.business.signInRequired'),
        '403': t('errors.business.forbidden'),
        '409': t('errors.business.conflict'),
        '422': t('errors.business.refused'),
        'manual.format-unsupported': t('manuals.errors.format'),
        'manual.too-large': t('manuals.errors.size'),
        'manual.order-outdated': t('manuals.errors.orderOutdated'),
        'manual.not-found': t('manuals.errors.notFound'),
    };
}
