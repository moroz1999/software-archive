import type {TFunction} from 'i18next';
import type {BusinessMessages} from '@/shared/api';

/** Texts for the business errors storing a screenshot taken in the emulator can receive. */
export function screenshotMessages(t: TFunction): BusinessMessages {
    return {
        '401': t('release.screenshot.errors.signInRequired'),
        '403': t('release.screenshot.errors.forbidden'),
        '409': t('release.screenshot.errors.conflict'),
        '422': t('release.screenshot.errors.refused'),
    };
}
