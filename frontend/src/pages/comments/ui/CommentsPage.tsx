import {useTranslation} from 'react-i18next';
import {LatestComments, LatestCommentsProvider} from '@/features/comment/latest';
import {PageLayout} from '@/shared/ui/page-layout';

/** Every comment of the archive, newest first. */
export function CommentsPage() {
    const {t} = useTranslation();
    return (
        <PageLayout title={t('pages.comments')}>
            <LatestCommentsProvider>
                <LatestComments/>
            </LatestCommentsProvider>
        </PageLayout>
    );
}
