import type {TFunction} from 'i18next';
import type {BusinessMessages} from '@/shared/api';

/** Texts for the business error codes a change of a discussion can receive; others fall back by status. */
export function commentMessages(t: TFunction): BusinessMessages {
    return {
        '401': t('comments.signIn'),
        'comment.not-yours': t('comments.notYours'),
        'comment.edit-time-over': t('comments.editTimeOver'),
    };
}
