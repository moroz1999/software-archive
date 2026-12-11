import {useTranslation} from 'react-i18next';
import {Journal, JournalProvider} from '@/features/journal/journal-list';
import {ManagementTabs} from '@/features/user/management-navigation';
import {PageLayout} from '@/shared/ui/page-layout';

/** What users did to the entries of the archive, read by an administrator. */
export function ManagementJournalPage() {
    const {t} = useTranslation();
    return (
        <PageLayout title={t('pages.journal')}>
            <ManagementTabs/>
            <JournalProvider>
                <Journal/>
            </JournalProvider>
        </PageLayout>
    );
}
